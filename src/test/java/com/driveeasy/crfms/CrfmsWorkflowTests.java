package com.driveeasy.crfms;

import com.driveeasy.crfms.entity.*;
import com.driveeasy.crfms.repository.*;
import com.driveeasy.crfms.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class CrfmsWorkflowTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired private UserRepository userRepository;
    @Autowired private BranchRepository branchRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private RegistrationService registrationService;
    @Autowired private AdminService adminService;
    @Autowired private BranchService branchService;
    @Autowired private VehicleService vehicleService;
    @Autowired private CustomerVerificationService verificationService;
    @Autowired private BookingService bookingService;
    @Autowired private DriverAssignmentService driverAssignmentService;
    @Autowired private RentalLifecycleService rentalLifecycleService;
    @Autowired private MaintenanceService maintenanceService;
    @Autowired private NotificationService notificationService;
    @Autowired private RatingComplaintService ratingComplaintService;
    @Autowired private ReportService reportService;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private User ensureUser(String email, String name, User.Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setFullName(name);
            u.setPhone("03001234567");
            u.setPassword(passwordEncoder.encode("TestPass@123"));
            u.setRole(role);
            u.setActive(true);
            return userRepository.save(u);
        });
    }

    private Branch ensureBranch(String name, String city) {
        return branchRepository.findAll().stream()
                .filter(b -> b.getBranchName().equals(name) && b.getCity().equals(city))
                .findFirst()
                .orElseGet(() -> {
                    Branch b = new Branch();
                    b.setBranchName(name);
                    b.setCity(city);
                    b.setAddress("Test Road");
                    b.setPhone("091-111111");
                    b.setActive(true);
                    return branchRepository.save(b);
                });
    }

    private Vehicle ensureVehicle(String reg, Branch branch, double rate) {
        return vehicleRepository.findAll().stream()
                .filter(v -> v.getRegistrationNumber().equals(reg))
                .findFirst()
                .orElseGet(() -> {
                    Vehicle v = new Vehicle();
                    v.setRegistrationNumber(reg);
                    v.setBrand("Toyota");
                    v.setModel("Corolla");
                    v.setYear(2024);
                    v.setCategory("Sedan");
                    v.setTransmission("Automatic");
                    v.setFuelType("Petrol");
                    v.setDailyRate(rate);
                    v.setMileage(10000);
                    v.setBranch(branch);
                    v.setStatus(Vehicle.VehicleStatus.AVAILABLE);
                    v.setActive(true);
                    return vehicleRepository.save(v);
                });
    }

    @Test
    void testPublicRoutesAndRoleBasedAccessControl() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/search")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());

        // Anonymous redirected to login
        mockMvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());

        // Customer blocked from Admin, Staff, Fleet, Driver routes
        mockMvc.perform(get("/admin/dashboard").with(user("cust@test.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/branches").with(user("cust@test.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/bookings").with(user("cust@test.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/vehicles").with(user("cust@test.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/driver/dashboard").with(user("cust@test.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());

        // Admin can access admin dashboard & reports CSV
        ensureUser("admin_rbac@test.com", "Admin RBAC", User.Role.ADMIN);
        mockMvc.perform(get("/admin/dashboard").with(user("admin_rbac@test.com").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/csv").with(user("admin_rbac@test.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv"));
    }

    @Test
    void testRegistrationAndAdminAccountToggle() {
        registrationService.registerCustomer("Test Customer", "newcust1@test.com", "03001112223", "Secret123");
        User saved = userRepository.findByEmail("newcust1@test.com").orElseThrow();
        assertEquals(User.Role.CUSTOMER, saved.getRole());
        assertTrue(passwordEncoder.matches("Secret123", saved.getPassword()));

        assertThrows(IllegalArgumentException.class, () ->
                registrationService.registerCustomer("Dup", "newcust1@test.com", "0300", "Secret123"));

        User admin = ensureUser("admin_acc@test.com", "Admin", User.Role.ADMIN);
        adminService.createStaffAccount("Staff One", "staff1@test.com", "0300", "Staff123", User.Role.BRANCH_STAFF);
        User staff = userRepository.findByEmail("staff1@test.com").orElseThrow();
        assertTrue(staff.isActive());

        adminService.toggleAccountStatus(staff.getId(), admin.getEmail());
        assertFalse(userRepository.findById(staff.getId()).orElseThrow().isActive());

        assertThrows(IllegalArgumentException.class, () ->
                adminService.toggleAccountStatus(admin.getId(), admin.getEmail()));
    }

    @Test
    void testVerificationAndSelfDriveEligibilityRules() {
        User staff = ensureUser("staff_ver@test.com", "Staff Ver", User.Role.BRANCH_STAFF);
        User youngCustomer = ensureUser("young@test.com", "Young Cust", User.Role.CUSTOMER);

        MockMultipartFile dummyCnic = new MockMultipartFile("cnicFile", "cnic.jpg", "image/jpeg", "dummy-cnic".getBytes());
        MockMultipartFile dummyLic = new MockMultipartFile("licenseFile", "lic.pdf", "application/pdf", "dummy-lic".getBytes());

        // Under 21 customer
        CustomerVerification cv = verificationService.submitVerification(
                youngCustomer.getEmail(),
                LocalDate.now().minusYears(19),
                "17301-1234567-1",
                "DL-9999",
                LocalDate.now().plusYears(2),
                dummyCnic,
                dummyLic
        );
        assertEquals(CustomerVerification.VerificationStatus.PENDING, cv.getStatus());

        verificationService.reviewVerification(cv.getId(), CustomerVerification.VerificationStatus.APPROVED, null, staff.getEmail());
        String reason = verificationService.getSelfDriveIneligibilityReason(
                youngCustomer, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        assertNotNull(reason);
        assertTrue(reason.contains("21"));
    }

    @Test
    void testEndToEndBookingPickupReturnInvoiceRatingAndOverlapPrevention() {
        User admin = ensureUser("admin_e2e@test.com", "Admin E2E", User.Role.ADMIN);
        User staff = ensureUser("staff_e2e@test.com", "Staff E2E", User.Role.BRANCH_STAFF);
        User driver = ensureUser("driver_e2e@test.com", "Driver E2E", User.Role.DRIVER);
        User custA = ensureUser("custa@test.com", "Customer A", User.Role.CUSTOMER);
        User custB = ensureUser("custb@test.com", "Customer B", User.Role.CUSTOMER);

        Branch b1 = ensureBranch("E2E Main", "Peshawar");
        Branch b2 = ensureBranch("E2E Blue Area", "Islamabad");
        Vehicle v = ensureVehicle("E2E-101", b1, 5000.0);

        LocalDate pDate = LocalDate.now().plusDays(2);
        LocalDate rDate = LocalDate.now().plusDays(5); // 3 days

        // Booking with driver & different return branch
        Booking booking = bookingService.createBooking(
                custA.getEmail(), v.getId(), b1.getId(), b2.getId(), pDate, rDate, true);
        assertEquals(Booking.BookingStatus.PENDING, booking.getStatus());
        // 3 * 5000 (base) + 3 * 2000 (driver) + 2000 (diff branch) = 23000
        assertEquals(23000.0, booking.getTotalAmount(), 0.01);

        // Overlapping booking by Customer B must fail
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.createBooking(custB.getEmail(), v.getId(), b1.getId(), b1.getId(),
                        pDate.plusDays(1), rDate.plusDays(1), true));

        // IDOR: Customer B cannot cancel Customer A's booking
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.cancelBooking(booking.getId(), custB.getEmail()));

        // Pay simulated deposit
        bookingService.paySimulatedDeposit(booking.getId(), custA.getEmail(), Payment.PaymentMethod.SIMULATED_CARD);
        assertEquals(Booking.DepositStatus.PAID, bookingRepository.findById(booking.getId()).orElseThrow().getDepositStatus());

        // Approve & Assign Driver
        bookingService.approveBooking(booking.getId());
        driverAssignmentService.assignDriver(booking.getId(), driver.getId(), staff.getEmail(), "On time");
        assertEquals(1, driverAssignmentService.getDriverTrips(driver.getEmail()).size());

        // Pickup & Rental Agreement
        RentalAgreement agreement = rentalLifecycleService.processPickup(
                booking.getId(), LocalDateTime.now(), 10000, 100, "No scratches", true, null, staff.getEmail());
        assertNotNull(agreement.getAgreementNumber());
        assertEquals(Vehicle.VehicleStatus.RENTED, vehicleRepository.findById(v.getId()).orElseThrow().getStatus());

        // Rating blocked before completion
        assertThrows(IllegalArgumentException.class, () ->
                ratingComplaintService.submitRating(booking.getId(), custA.getEmail(), 5, "Great"));

        // Return & Invoice (1000 km driven, 750 allowed -> 250 extra km * 50 = 12500 + 500 damage)
        Invoice invoice = rentalLifecycleService.processReturn(
                booking.getId(), rDate.atTime(17, 0), 11000, 100, "Minor bumper scratch", 500.0,
                "MINOR_DAMAGE", null, staff.getEmail());
        assertNotNull(invoice.getInvoiceNumber());
        assertEquals(12500.0, invoice.getExtraMileageCharge(), 0.01);
        assertEquals(500.0, invoice.getDamageCharge(), 0.01);
        assertEquals(10000.0, invoice.getDepositDeduction(), 0.01);
        assertEquals(0.0, invoice.getRefundAmount(), 0.01);
        // Original booking totalAmount preserved
        assertEquals(23000.0, bookingRepository.findById(booking.getId()).orElseThrow().getTotalAmount(), 0.01);

        // IDOR: Customer B cannot view Customer A's invoice
        assertThrows(IllegalArgumentException.class, () ->
                rentalLifecycleService.getInvoiceForUser(invoice.getId(), custB.getEmail()));

        // Rating allowed after completion
        ratingComplaintService.submitRating(booking.getId(), custA.getEmail(), 5, "Smooth ride!");
        assertEquals(1, ratingComplaintService.getAllRatings().size());

        // Complaint submission & response
        ratingComplaintService.submitComplaint(custA.getEmail(), booking.getId(), "AC Issue", "AC was weak");
        Complaint c = ratingComplaintService.getCustomerComplaints(custA.getEmail()).get(0);
        ratingComplaintService.respondToComplaint(c.getId(), Complaint.ComplaintStatus.RESOLVED, "Checked and fixed", staff.getEmail());

        // Notifications created
        assertTrue(notificationService.getUserNotifications(custA.getEmail()).size() > 0);
        assertNotNull(reportService.getAdminDashboardStats().get("revenue"));
    }

    @Test
    void testMaintenanceBlocksSearchAndBookingAndSafeDeactivation() {
        User fleet = ensureUser("fleet_m@test.com", "Fleet M", User.Role.FLEET_MANAGER);
        Branch b = ensureBranch("Maint Branch", "Lahore");
        Vehicle v = ensureVehicle("MNT-777", b, 4000.0);

        maintenanceService.addMaintenanceRecord(
                v.getId(), "Engine Tune-up", LocalDate.now(), 12000, 8500.0,
                17000, LocalDate.now().plusMonths(3), "Routine", fleet.getEmail());

        assertEquals(Vehicle.VehicleStatus.UNDER_MAINTENANCE, vehicleRepository.findById(v.getId()).orElseThrow().getStatus());
        assertTrue(vehicleService.searchAvailableVehicles("Lahore", null, null, null, null, null, null)
                .stream().noneMatch(item -> item.getId().equals(v.getId())));

        MaintenanceRecord rec = maintenanceService.getVehiclesDueForMaintenance().stream()
                .filter(item -> item.getId().equals(v.getId())).findFirst().map(x ->
                        context.getBean(MaintenanceRecordRepository.class).findByVehicleIdOrderByMaintenanceDateDesc(x.getId()).get(0))
                .orElseThrow();

        maintenanceService.completeMaintenance(rec.getId());
        assertEquals(Vehicle.VehicleStatus.AVAILABLE, vehicleRepository.findById(v.getId()).orElseThrow().getStatus());

        // Safe deactivation when maintenance history exists
        String msg = vehicleService.safeRemoveOrDeactivate(v.getId());
        assertTrue(msg.contains("deactivated"));
        assertFalse(vehicleRepository.findById(v.getId()).orElseThrow().isActive());

        // Safe delete when no history exists
        Vehicle fresh = ensureVehicle("DEL-999", b, 3500.0);
        String delMsg = vehicleService.safeRemoveOrDeactivate(fresh.getId());
        assertTrue(delMsg.contains("deleted"));
    }
}
