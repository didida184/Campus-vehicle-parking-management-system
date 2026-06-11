package com.example.car_park.controller;

import com.example.car_park.entity.AdminAccount;
import com.example.car_park.entity.ParkingFeeRule;
import com.example.car_park.entity.ParkingOrder;
import com.example.car_park.entity.Spots;
import com.example.car_park.entity.UserAccount;
import com.example.car_park.entity.UserVehicle;
import com.example.car_park.entity.parking_spots;

import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class AllController {
    @Autowired
    private com.example.car_park.service.ParkingSpotService parkingSpotService;

    @Autowired
    private com.example.car_park.service.AdminService adminService;

    @Autowired
    private com.example.car_park.service.UserService userService;

    @Autowired
    private com.example.car_park.service.VehicleService vehicleService;

    @Autowired
    private com.example.car_park.service.ParkingFeeService parkingFeeService;

    @Autowired
    private com.example.car_park.service.ParkingOrderService parkingOrderService;

    @Autowired
    private com.example.car_park.service.VehicleValidationService vehicleValidationService;


    /**
     * 添加停车位
     * 接收前端传来的停车位信息，转换为实体对象后调用Service层进行添加操作
     * @param spots 停车位信息，包含经纬度、状态和编号
     * @return 操作结果，包含是否已存在、停车位ID、距离等信息
     */
    @PostMapping("/getParkingSpotsById")
    public ResponseEntity<Map<String, Object>> InputData(@RequestBody Spots spots) {
        try {
            // 将DTO转换为实体对象，并设置默认状态
            parking_spots parkspots = new parking_spots();
            parkspots.setLng(spots.getLng());
            parkspots.setLat(spots.getLat());
            if (spots.getStatus() != null) {
                parkspots.setStatus(spots.getStatus());
            } else {
                parkspots.setStatus((short) 0);
            }
            parkspots.setNumber(spots.getNumber());
            Map<String, Object> result = parkingSpotService.InsertSpots(parkspots);
            return ok(result);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "操作失败" + e.getMessage());
        }
    }

    /**
     * 获取所有停车位信息
     * 将停车位实体数据转换为前端所需的DTO格式，包含位置坐标、状态和编号等信息
     * @return 停车位列表，每个元素包含编号、位置坐标、状态和更新时间
     */
    @GetMapping("/getAllParkingSpots")
    public ResponseEntity<Map<String, Object>> getAllParkingSpots() {
        try {
            // 将停车位实体列表转换为DTO列表，适配前端数据结构
            List<LngLatStatusDto> data = parkingSpotService.GetAllParkingSpots().stream()
                                                        .map(this::toParkingSpotDto)
                                                        .toList();
            System.out.println(data);
            return ok(data);
        } catch (Exception e) {
        return fail(HttpStatus.INTERNAL_SERVER_ERROR, "操作失败" + e.getMessage());
        }
    }

    @GetMapping("/parking-spots/{id}")
    public ResponseEntity<Map<String, Object>> getParkingSpotById(@PathVariable long id) {
    try {
    return ok(toParkingSpotDto(parkingSpotService.GetParkingSpotById(id)));
    } catch (IllegalArgumentException e) {
    return fail(HttpStatus.BAD_REQUEST, e.getMessage());
    } catch (Exception e) {
    return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取停车位详情失败" + e.getMessage());
    }
    }

    //更新车位
    @PutMapping("/parking-spots/{id}")
    public ResponseEntity<Map<String, Object>> updateParkingSpot(@PathVariable long id,
                                                                 @RequestBody Map<String, Object> request) {
        try {
            parking_spots spot = buildParkingSpotFromRequest(id, request);
            parking_spots updated = parkingSpotService.UpdateParkingSpot(spot);
            return ok(toParkingSpotDto(updated));
        } catch (IllegalArgumentException e) {
        return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "更新停车位失败" + e.getMessage());
        }
    }

    @PutMapping("/parking-spots/{id}/status")
    public ResponseEntity<Map<String, Object>> updateParkingSpotStatus(@PathVariable long id,
                                                                       @RequestBody Map<String, Object> request) {
        try {
            Short status = parseSpotStatus(request.get("status"));
             if (status == null) {
            return fail(HttpStatus.BAD_REQUEST, "状态不能为空");
            }
       parkingSpotService.UpdateParkingSpotStatus(id, status);
        return ok(toParkingSpotDto(parkingSpotService.GetParkingSpotById(id)));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
            } catch (Exception e) {
                return fail(HttpStatus.INTERNAL_SERVER_ERROR, "纠正状态失败" + e.getMessage());
                }
    }

    @GetMapping("/admin/dashboard/parking-stats")
    public ResponseEntity<Map<String, Object>> getParkingStats() {
        try {
            return ok(parkingSpotService.GetParkingStats());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取车位统计失败" + e.getMessage());
        }
    }

    private final AtomicInteger dailyUploadCount = new AtomicInteger(0);
    private final AtomicInteger dailyFailureCount = new AtomicInteger(0);
    private LocalDate currentDate = LocalDate.now();

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam("action") String action) throws IOException {
        try {
            if (file == null || file.isEmpty()) {
                return fail(HttpStatus.BAD_REQUEST, "上传文件不能为空");
            }
            if (action == null) {
                return fail(HttpStatus.BAD_REQUEST, "进出状态不能为空");
            }
            dailyUploadCount.incrementAndGet();
            Path tempFile = Files.createTempFile("parkimg-", ".jpg");//在系统临时目录生成唯一文件名的临时文件
            file.transferTo(tempFile);//文件数据写入临时路径
            String pythonServiceUrl = "http://localhost:5000/analyze";
            RestTemplate rt = new RestTemplate();//用于向其他服务发起HTTP请求
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();//请求体容器
            body.add("file", new FileSystemResource(tempFile.toFile()));//转换、封装和添加文件数据
            HttpHeaders headers = new HttpHeaders();//
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);//设置请求头的内容类型为multipart/form-data
            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> result;
            try {
                result = rt.postForEntity(pythonServiceUrl, requestEntity, Map.class);//Map.class用于指定期望的返回数据类型为 Map
            } catch (Exception e) {
                Files.deleteIfExists(tempFile);//删除临时文件
                dailyFailureCount.incrementAndGet();//失败次数加1
                return fail(HttpStatus.SERVICE_UNAVAILABLE, "AI 识别服务不可用，请稍后重试：" + e.getMessage());
            }
            if (result.getBody() == null) {
                Files.deleteIfExists(tempFile);
                dailyFailureCount.incrementAndGet();
                return fail(HttpStatus.INTERNAL_SERVER_ERROR, "AI 识别服务返回数据为空");
            }
            Boolean occupiedObj = (Boolean) result.getBody().get("occupied");
            String plate = (String) result.getBody().get("license_plate");
            if (occupiedObj == null) {
                Files.deleteIfExists(tempFile);
                dailyFailureCount.incrementAndGet();
                return fail(HttpStatus.INTERNAL_SERVER_ERROR, "AI 识别服务返回数据格式错误");
            }
            boolean occupied = occupiedObj;
            
            String validationCode = vehicleValidationService.validateVehicleAction(plate, action);//验证车辆行为
           
            Files.deleteIfExists(tempFile);
            Map<String, Object> response = baseOk();
            response.put("success", true);
            response.put("occupied", occupied);
            response.put("licensePlate", plate);
            response.put("validationCode", validationCode);
            response.put("message", "图片上传并分析成功");
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "文件处理失败" + e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "上传处理失败" + e.getMessage());
        }
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void resetDailyUploadCount() {
        dailyUploadCount.set(0);
        dailyFailureCount.set(0);
        currentDate = LocalDate.now();
    }

    @GetMapping("/upload/daily-count")
    public ResponseEntity<Map<String, Object>> getDailyUploadCount() {
        try {
            Map<String, Object> res = new HashMap<>();
            res.put("dailyUploadCount", dailyUploadCount.get());
            int totalAttempts = dailyUploadCount.get();
            double successRate = totalAttempts > 0 ?
                    Math.round(((dailyUploadCount.get()-dailyFailureCount.get()) * 100.0 / totalAttempts) * 1000) / 1000.0 : 0.0;
            res.put("dailyUploadRate", successRate);
            return ok(res);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取上传次数失败" + e.getMessage());
        }
    }

    @GetMapping("/fee-rule")
    public ResponseEntity<Map<String, Object>> getActiveFeeRule() {
        try {
            return ok(parkingFeeService.GetActiveFeeRule());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取收费规则失败" + e.getMessage());
        }
    }

    @PostMapping("/fee-rule")
    public ResponseEntity<Map<String, Object>> saveFeeRule(@RequestBody Map<String, Object> request) {
        try {
            ParkingFeeRule rule = new ParkingFeeRule();
            rule.setId(request.get("id") != null ? ((Number) request.get("id")).longValue() : null);
            rule.setRuleName((String) request.get("ruleName"));
            rule.setFreeMinutes(((Number) request.get("freeMinutes")).intValue());
            rule.setBillingUnitMinutes(((Number) request.get("billingUnitMinutes")).intValue());
            rule.setHourlyRate(new BigDecimal(request.get("hourlyRate").toString()));
            rule.setDailyCap(new BigDecimal(request.get("dailyCap").toString()));
            rule.setEnabled(1);
            ParkingFeeRule savedRule = parkingFeeService.SaveFeeRule(rule);
            return ok(savedRule);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "保存收费规则失败" + e.getMessage());
        }
    }

    @GetMapping("/order/current")
    public ResponseEntity<Map<String, Object>> getCurrentOrder(@RequestParam Long userId) {
        try {
            ParkingOrder order = parkingOrderService.GetUserCurrentOrder(userId);
            if (order == null) {
                return ok(null);
            }
            return ok(order);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取当前订单失败" + e.getMessage());
        }
    }

    @GetMapping("/order/user")
    public ResponseEntity<Map<String, Object>> getUserOrders(@RequestParam Long userId) {
        try {
            List<ParkingOrder> orders = parkingOrderService.GetUserParkingOrders(userId);
            return ok(orders);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取用户订单失败" + e.getMessage());
        }
    }

    @GetMapping("/order/all")
    public ResponseEntity<Map<String, Object>> getAllOrders() {
        try {
            List<ParkingOrder> orders = parkingOrderService.GetAllParkingOrders();
            return ok(orders);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取全部订单失败" + e.getMessage());
        }
    }

    @PostMapping("/order/start")
    public ResponseEntity<Map<String, Object>> startParkingOrder(@RequestBody Map<String, Long> request) {
        try {
            Long userId = request.get("userId");
            Long vehicleId = request.get("vehicleId");
            Long spaceId = request.get("spaceId");
            if (userId == null || vehicleId == null || spaceId == null) {
                return fail(HttpStatus.BAD_REQUEST, "缺少必要参数");
            }
            ParkingOrder order = parkingOrderService.StartParkingOrder(userId, vehicleId, spaceId);
            return ok(order);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "开始停车失败：" + e.getMessage());
        }
    }

    @PostMapping("/order/finish")
    public ResponseEntity<Map<String, Object>> finishParkingOrder(@RequestBody Map<String, Long> request) {
        try {
            Long orderId = request.get("orderId");
            Long userId = request.get("userId");
            if (orderId == null || userId == null) {
                return fail(HttpStatus.BAD_REQUEST, "缺少必要参数");
            }
            ParkingOrder order = parkingOrderService.FinishParkingOrder(orderId, userId);
            return ok(order);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "结束停车失败" + e.getMessage());
        }
    }

    @PostMapping("/order/pay")
    public ResponseEntity<Map<String, Object>> payParkingOrder(@RequestBody Map<String, Long> request) {
        try {
            Long orderId = request.get("orderId");
            Long userId = request.get("userId");
            if (orderId == null || userId == null) {
                return fail(HttpStatus.BAD_REQUEST, "缺少必要参数");
            }
            ParkingOrder order = parkingOrderService.PayParkingOrder(orderId, userId);
            return ok(order);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "支付失败" + e.getMessage());
        }
    }

    @PostMapping("/order/calculate")
    public ResponseEntity<Map<String, Object>> calculateParkingFee(@RequestBody Map<String, Long> request) {
        try {
            Long durationMinutes = request.get("durationMinutes");
            if (durationMinutes == null) {
                return fail(HttpStatus.BAD_REQUEST, "缺少停车时长参数");
            }
            Map<String, Object> result = parkingFeeService.CalculateParkingFee(durationMinutes);
            return ok(result);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "费用计算失败" + e.getMessage());
        }
    }

    @GetMapping("/admin/fee-stats")
    public ResponseEntity<Map<String, Object>> getFeeStats(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        try {
            LocalDate start = LocalDate.parse(startDate);
            LocalDate end = LocalDate.parse(endDate);
            Map<String, Object> stats = parkingOrderService.GetFeeStatistics(start, end);
            return ok(stats);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取收费统计失败" + e.getMessage());
        }
    }

    @PostMapping("/register/admin")
    public ResponseEntity<Map<String, Object>> registerAdmin(@RequestBody Map<String, String> request) {
        try {
            AdminAccount adminAccount = buildAdminFromRequest(request);
            adminAccount.setPasswordHash(request.get("password"));
            adminService.InsertAdmin(adminAccount);
            return ok(Map.of("adminId", adminAccount.getId()));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "操作失败" + e.getMessage());
        }
    }

    @PostMapping("/register/user")
    public ResponseEntity<Map<String, Object>> registerUser(@RequestBody USER user) {
        try {
            if (user.getIdCard() == null || userService.IsExistIdCard(user.getIdCard())) {
                return fail(HttpStatus.BAD_REQUEST, "身份证已被使用");
            }
            if (user.getPhone() == null || userService.IsExistPhone(user.getPhone())) {
                return fail(HttpStatus.BAD_REQUEST, "手机号已被使用");
            }
            UserAccount userAccount = new UserAccount();
            userAccount.setIdCard(user.getIdCard());
            userAccount.setPhone(user.getPhone());
            userAccount.setName(user.getName());
            userAccount.setPasswordHash(user.getPassword());
            userAccount.setCanceledAt("temporary".equals(user.accountType) ? user.getExpiryDate() : null);
            userService.InsertUser(userAccount);
            return ok(Map.of("userId", userAccount.getId()));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "用户注册操作失败" + e.getMessage());
        }
    }

    @PostMapping("/vehicle/bind")
    public ResponseEntity<Map<String, Object>> InsertVehicle(@RequestBody UserVehicle vehicle) {
        try {
            vehicleService.InsertUserVehicle(vehicle);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "车辆绑定操作失败" + e.getMessage());
        }
    }

    @PostMapping("/login/user")
    public ResponseEntity<Map<String, Object>> UserLogin(@RequestBody Map<String, String> request) {
        try {
            String idCard = request.get("idCard");
            String password = request.get("password");
            if (idCard == null || password == null) {
                return fail(HttpStatus.BAD_REQUEST, "账号和密码不能为空");
            }
            long userId = userService.UserLogin(idCard, password);
            return ok(Map.of("userId", userId));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "用户登录操作失败" + e.getMessage());
        }
    }

    @PostMapping("/login/admin")
    public ResponseEntity<Map<String, Object>> AdminLogin(@RequestBody Map<String, String> request) {
        try {
            String employeeId = request.get("employeeId");
            String password = request.get("password");
            if (employeeId == null || password == null) {
                return fail(HttpStatus.BAD_REQUEST, "账号和密码不能为空");
            }
            long adminId = adminService.AdminLogin(employeeId, password);
            return ok(Map.of("adminId", adminId));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "管理员登录操作失败：" + e.getMessage());
        }
    }

    @GetMapping("/user/info")
    public ResponseEntity<Map<String, Object>> GetUserInfo(@RequestParam Long id) {
        try {
            UserAccount user = userService.GetUserInfo(id);
            String accountType = user.getCanceledAt() == null ? "permanent" : "temporary";
            Map<String, Object> userData = new HashMap<>();
            userData.put("name", user.getName());
            userData.put("idCard", user.getIdCard());
            userData.put("phone", user.getPhone());
            userData.put("accountType", accountType);
            userData.put("expiryDate", user.getCanceledAt());
            userData.put("createTime", user.getCreatedAt());
            return ok(userData);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取用户信息操作失败" + e.getMessage());
        }
    }

    @GetMapping("/admin/info")
    public ResponseEntity<Map<String, Object>> GetAdminInfo(@RequestParam Long id) {
        try {
            return ok(toAdminData(adminService.GetAdminInfo(id)));
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取管理员信息操作失败：" + e.getMessage());
        }
    }

    @GetMapping("/admin/employees")
    public ResponseEntity<Map<String, Object>> getAdminEmployees() {
        try {
            List<Map<String, Object>> data = adminService.GetAllAdmins().stream()
                    .map(this::toAdminData)
                    .toList();
            return ok(data);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取员工列表失败" + e.getMessage());
        }
    }

    @PostMapping("/admin/employees")
    public ResponseEntity<Map<String, Object>> createAdminEmployee(@RequestBody Map<String, String> request) {
        try {
            AdminAccount admin = buildAdminFromRequest(request);
            admin.setPasswordHash(request.get("password"));
            adminService.InsertAdmin(admin);
            return ok(toAdminData(admin));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "新增员工失败" + e.getMessage());
        }
    }

    @PutMapping("/admin/employees/{id}")
    public ResponseEntity<Map<String, Object>> updateAdminEmployee(@PathVariable Long id,
                                                                   @RequestBody Map<String, String> request) {
        try {
            AdminAccount admin = buildAdminFromRequest(request);
            admin.setPasswordHash(request.get("password"));
            adminService.UpdateAdmin(id, admin);
            return ok(toAdminData(adminService.GetAdminInfo(id)));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "编辑员工失败" + e.getMessage());
        }
    }

    @DeleteMapping("/admin/employees/{id}")
    public ResponseEntity<Map<String, Object>> deleteAdminEmployee(@PathVariable Long id) {
        try {
            adminService.DeleteAdmin(id);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "删除员工失败" + e.getMessage());
        }
    }

    @GetMapping("/admin/users")
    public ResponseEntity<Map<String, Object>> getAdminUsers() {
        try {
            return ok(userService.GetAdminUsers());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取用户列表失败" + e.getMessage());
        }
    }

    @PostMapping("/admin/users")
    public ResponseEntity<Map<String, Object>> createAdminUser(@RequestBody Map<String, String> request) {
        try {
            UserAccount user = buildUserFromRequest(request);
            userService.InsertUser(user);
            return ok(Map.of("userId", user.getId()));
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "新增用户失败" + e.getMessage());
        }
    }

    @PutMapping("/admin/users/{id}")
    public ResponseEntity<Map<String, Object>> updateAdminUser(@PathVariable Long id,
                                                               @RequestBody Map<String, String> request) {
        try {
            UserAccount user = buildUserFromRequest(request);
            userService.UpdateUser(id, user);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "编辑用户失败" + e.getMessage());
        }
    }

    @PutMapping("/admin/users/{id}/expiry")
    public ResponseEntity<Map<String, Object>> updateAdminUserExpiry(@PathVariable Long id,
                                                                     @RequestBody Map<String, String> request) {
        try {
            LocalDate expiryDate = parseExpiryDate(request);
            userService.UpdateUserExpiry(id, expiryDate);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "修改用户有效期失败：" + e.getMessage());
        }
    }

    @PutMapping("/admin/users/{id}/disable")
    public ResponseEntity<Map<String, Object>> disableAdminUser(@PathVariable Long id) {
        try {
            userService.DisableUser(id);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "禁用用户失败" + e.getMessage());
        }
    }

    @GetMapping("/vehicle/list")
    public ResponseEntity<Map<String, Object>> getVehicleList(@RequestParam Long userId) {
        try {
            if (userId == null) {
                return fail(HttpStatus.BAD_REQUEST, "缺少用户 ID 参数");
            }
            Map<String, Object> response = baseOk();
            response.put("success", true);
            response.put("data", vehicleService.GetUserVehicles(userId));
            response.put("message", "获取车辆列表成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "获取车辆列表失败");
        }
    }

    @PostMapping("/vehicle/set-primary")
    public ResponseEntity<Map<String, Object>> setPrimaryVehicle(@RequestBody Map<String, Long> request) {
        try {
            Long vehicleId = request.get("vehicleId");
            if (vehicleId == null) {
                return fail(HttpStatus.BAD_REQUEST, "车辆 ID 不能为空");
            }
            UserVehicle vehicle = vehicleService.GetUserVehicleById(vehicleId);
            if (vehicle == null) {
                return fail(HttpStatus.BAD_REQUEST, "车辆不存在");
            }
            vehicleService.SetPrimaryVehicle(vehicle.getUserId(), vehicleId);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "设置主车失败" + e.getMessage());
        }
    }

    @DeleteMapping("/vehicle/unbind/{vehicleId}")
    public ResponseEntity<Map<String, Object>> unbindVehicle(@PathVariable Long vehicleId) {
        try {
            vehicleService.UnbindVehicle(vehicleId);
            return ok(null);
        } catch (IllegalArgumentException e) {
            return fail(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return fail(HttpStatus.INTERNAL_SERVER_ERROR, "解绑失败" + e.getMessage());
        }
    }

    private AdminAccount buildAdminFromRequest(Map<String, String> request) {
        AdminAccount admin = new AdminAccount();
        admin.setEmployeeNo(firstPresent(request, "employeeNo", "employeeId"));
        admin.setIdCard(request.get("idCard"));
        admin.setPhoneNumber(firstPresent(request, "phoneNumber", "phone"));
        admin.setName(request.get("name"));
        return admin;
    }

    private UserAccount buildUserFromRequest(Map<String, String> request) {
        UserAccount user = new UserAccount();
        user.setIdCard(request.get("idCard"));
        user.setPhone(request.get("phone"));
        user.setName(request.get("name"));
        user.setPasswordHash(request.get("password"));
        user.setCanceledAt(parseExpiryDate(request));
        return user;
    }

    private LocalDate parseExpiryDate(Map<String, String> request) {
        String accountType = request.get("accountType");
        String expiryDate = request.get("expiryDate");
        if ("永久".equals(accountType) || "permanent".equals(accountType)) {
            return null;
        }
        if (expiryDate == null || expiryDate.trim().isEmpty() || "-".equals(expiryDate)) {
            return null;
        }
        return LocalDate.parse(expiryDate.substring(0, 10));
    }

    private String firstPresent(Map<String, String> request, String first, String second) {
        String value = request.get(first);
        return value != null ? value : request.get(second);
    }

    private Map<String, Object> toAdminData(AdminAccount admin) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", admin.getId());
        data.put("employeeNo", admin.getEmployeeNo());
        data.put("idCard", admin.getIdCard());
        data.put("phone", admin.getPhoneNumber());
        data.put("phoneNumber", admin.getPhoneNumber());
        data.put("name", admin.getName());
        data.put("createdAt", admin.getCreatedAt());
        data.put("createTime", admin.getCreatedAt());
        return data;
    }

    private ResponseEntity<Map<String, Object>> ok(Object data) {
        Map<String, Object> response = baseOk();
        response.put("data", data);
        return ResponseEntity.ok(response);
    }

private Map<String, Object> baseOk() {
Map<String, Object> response = new HashMap<>();
response.put("code", 200);
response.put("message", "success");
return response;
}

private LngLatStatusDto toParkingSpotDto(parking_spots parkingSpot) {
LngLatStatusDto dto = new LngLatStatusDto();
dto.setId(parkingSpot.getId());
dto.setNumber(parkingSpot.getNumber());
if (parkingSpot.getLng() != null && parkingSpot.getLat() != null) {
dto.setPosition(new double[]{
parkingSpot.getLng().doubleValue(),
parkingSpot.getLat().doubleValue()
});
}
dto.setStatus(parkingSpot.getStatus());
dto.setStatusFromShort(parkingSpot.getStatus());
dto.setUpdatedAt(parkingSpot.getUpdatedAt());
return dto;
}

private parking_spots buildParkingSpotFromRequest(long id, Map<String, Object> request) {
parking_spots spot = new parking_spots();
spot.setId(id);
spot.setNumber(asString(request.get("number")));
spot.setLng(asBigDecimal(request.get("lng")));
spot.setLat(asBigDecimal(request.get("lat")));
Short status = parseSpotStatus(request.get("status"));
spot.setStatus(status != null ? status : 0);
return spot;
}

private BigDecimal asBigDecimal(Object value) {
if (value == null) {
return null;
}
if (value instanceof BigDecimal bigDecimal) {
return bigDecimal;
}
return new BigDecimal(String.valueOf(value));
}

private Short parseSpotStatus(Object value) {
if (value == null) {
return null;
}
if (value instanceof Number number) {
return number.shortValue();
}
String text = String.valueOf(value).trim();
if (text.isEmpty()) {
return null;
}
return Short.parseShort(text);
}

private String asString(Object value) {
if (value == null) {
return null;
}
String text = String.valueOf(value).trim();
return text.isEmpty() ? null : text;
}

private ResponseEntity<Map<String, Object>> fail(HttpStatus status, String message) {
Map<String, Object> response = new HashMap<>();
response.put("code", status.value());
response.put("success", false);
        response.put("message", message);
        response.put("data", null);
        return ResponseEntity.status(status).body(response);
    }

    @Data
public static class LngLatStatusDto {
private long id;
private double[] position;
        private Short status;
        private Timestamp updatedAt;
        private String statusNum;
        private String number;
        public LngLatStatusDto() {
        }

        public void setStatusFromShort(Short statusNum) {
            if (statusNum == null) {
                this.statusNum = "未知";
            } else if (statusNum == 0) {
                this.statusNum = "空闲";
            } else if (statusNum == 1) {
                this.statusNum = "占用";
            } else if (statusNum == 2) {
                this.statusNum = "维护";
            } else {
                this.statusNum = "未知";
}
}



        public double[] getPosition() {
            return position;
        }

        public void setPosition(double[] position) {
            this.position = position;
        }

        public Short getStatus() {
            return status;
        }

public void setStatus(Short status) {
this.status = status;
}

public long getId() {
return id;
}

public void setId(long id) {
this.id = id;
}

        public Timestamp getUpdatedAt() {
            return updatedAt;
        }

        public void setUpdatedAt(Timestamp updatedAt) {
            this.updatedAt = updatedAt;
        }

        public String getStatusNum() {
            return statusNum;
        }

        public void setStatusNum(String statusNum) {
            this.statusNum = statusNum;
        }

        public String getNumber() {
            return number;
        }

        public void setNumber(String number) {
            this.number = number;
        }
    }

    @Data
    public static class USER {
        private String accountType;
        private String idCard;
        private String phone;
        private String name;
        private String password;
        private LocalDate expiryDate;

        public USER() {
        }

        public USER(String accountType, String idCard, String phone, String name, String password, LocalDate expiryDate) {
            this.accountType = accountType;
            this.idCard = idCard;
            this.phone = phone;
            this.name = name;
            this.password = password;
            this.expiryDate = expiryDate;
        }

        public String getAccountType() {
            return accountType;
        }

        public void setAccountType(String accountType) {
            this.accountType = accountType;
        }

        public String getIdCard() {
            return idCard;
        }

        public void setIdCard(String idCard) {
            this.idCard = idCard;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public LocalDate getExpiryDate() {
            return expiryDate;
        }

        public void setExpiryDate(LocalDate expiryDate) {
            this.expiryDate = expiryDate;
        }
    }
}
