package com.deliverylog.config;

import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.*;
import com.deliverylog.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final PlatformAccountRepository platformAccountRepository;
    private final OrderRepository orderRepository;
    private final OrderAssignmentRepository assignmentRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final ShiftRepository shiftRepository;
    private final PayoutRepository payoutRepository;
    private final EarningRepository earningRepository;
    private final NotificationRepository notificationRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final ProblemCatalogRepository problemCatalogRepository;
    private final OrderReviewRepository orderReviewRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintMessageRepository complaintMessageRepository;
    private final WalletAccountRepository walletAccountRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            UserRepository userRepository,
            DeliveryPartnerRepository partnerRepository,
            PlatformAccountRepository platformAccountRepository,
            OrderRepository orderRepository,
            OrderAssignmentRepository assignmentRepository,
            OrderStatusHistoryRepository statusHistoryRepository,
            ShiftRepository shiftRepository,
            PayoutRepository payoutRepository,
            EarningRepository earningRepository,
            NotificationRepository notificationRepository,
            SupportTicketRepository supportTicketRepository,
            ProblemCatalogRepository problemCatalogRepository,
            OrderReviewRepository orderReviewRepository,
            ComplaintRepository complaintRepository,
            ComplaintMessageRepository complaintMessageRepository,
            WalletAccountRepository walletAccountRepository,
            WalletTransactionRepository walletTransactionRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
        this.platformAccountRepository = platformAccountRepository;
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.shiftRepository = shiftRepository;
        this.payoutRepository = payoutRepository;
        this.earningRepository = earningRepository;
        this.notificationRepository = notificationRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.problemCatalogRepository = problemCatalogRepository;
        this.orderReviewRepository = orderReviewRepository;
        this.complaintRepository = complaintRepository;
        this.complaintMessageRepository = complaintMessageRepository;
        this.walletAccountRepository = walletAccountRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }

        log.info("Seeding DeliveryLog initial demo dataset...");
        LocalDateTime now = LocalDateTime.now();

        User partnerUser = new User();
        partnerUser.setFullName("Arjun Sharma");
        partnerUser.setEmail("arjun.sharma@deliverylog.demo");
        partnerUser.setMobileNumber("+919876543210");
        partnerUser.setPasswordHash(passwordEncoder.encode("Demo@123"));
        partnerUser.setRole(Role.PARTNER);
        partnerUser.setActive(true);
        partnerUser = userRepository.save(partnerUser);

        DeliveryPartner partner = new DeliveryPartner();
        partner.setUser(partnerUser);
        partner.setPartnerCode("DL-IND-1042");
        partner.setVehicleType("Electric Scooter");
        partner.setVehicleNumber("KA-01-EV-4829");
        partner.setLicenseNumber("KA01-2023-0098412");
        partner.setCity("Bengaluru");
        partner.setDeliveryZone("Indiranagar & Koramangala");
        partner.setAvailabilityStatus(AvailabilityStatus.ONLINE);
        partner.setRating(new BigDecimal("4.92"));
        partner.setTotalCompletedDeliveries(3);
        partner = partnerRepository.save(partner);

        User adminUser = new User();
        adminUser.setFullName("Operations Admin");
        adminUser.setEmail("admin@deliverylog.demo");
        adminUser.setMobileNumber("+919800000001");
        adminUser.setPasswordHash(passwordEncoder.encode("Admin@123"));
        adminUser.setRole(Role.ADMIN);
        adminUser.setActive(true);
        adminUser = userRepository.save(adminUser);

        DeliveryPartner adminPartner = new DeliveryPartner();
        adminPartner.setUser(adminUser);
        adminPartner.setPartnerCode("DL-ADM-0001");
        adminPartner.setVehicleType("Operations Fleet");
        adminPartner.setVehicleNumber("KA-01-DL-0001");
        adminPartner.setCity("Bengaluru");
        adminPartner.setDeliveryZone("HQ");
        adminPartner.setAvailabilityStatus(AvailabilityStatus.OFFLINE);
        partnerRepository.save(adminPartner);

        seedPlatformAccounts(partner, now);
        seedOrdersAndEarnings(partner, partnerUser, now);
        seedShifts(partner, now);
        seedNotificationsAndSupport(partnerUser, now);

        log.info("DeliveryLog demo dataset seeded successfully.");
    }

    private void seedPlatformAccounts(DeliveryPartner partner, LocalDateTime now) {
        PlatformAccount zomato = new PlatformAccount();
        zomato.setPartner(partner);
        zomato.setPlatformName(PlatformName.ZOMATO);
        zomato.setExternalAccountId("ZMT-" + partner.getPartnerCode());
        zomato.setDisplayHandle("arjun.zmt.blr");
        zomato.setConnectionStatus(ConnectionStatus.CONNECTED);
        zomato.setIntegrationMode("DEMO");
        zomato.setLastSyncedAt(now.minusMinutes(12));

        PlatformAccount swiggy = new PlatformAccount();
        swiggy.setPartner(partner);
        swiggy.setPlatformName(PlatformName.SWIGGY);
        swiggy.setExternalAccountId("SWG-" + partner.getPartnerCode());
        swiggy.setDisplayHandle("arjun.swg.fleet");
        swiggy.setConnectionStatus(ConnectionStatus.CONNECTED);
        swiggy.setIntegrationMode("DEMO");
        swiggy.setLastSyncedAt(now.minusMinutes(18));

        PlatformAccount amazon = new PlatformAccount();
        amazon.setPartner(partner);
        amazon.setPlatformName(PlatformName.AMAZON);
        amazon.setConnectionStatus(ConnectionStatus.DISCONNECTED);
        amazon.setIntegrationMode("DEMO");

        platformAccountRepository.saveAll(List.of(zomato, swiggy, amazon));
    }

    private void seedOrdersAndEarnings(DeliveryPartner partner, User partnerUser, LocalDateTime now) {
        Order assign1 = createOrder(
                "DL-ZMT-9041", PlatformName.ZOMATO,
                "Truffles Indiranagar", "100 Feet Rd, Indiranagar, Bengaluru",
                "12.9718000", "77.6412000",
                "42, 4th Block, Koramangala, Bengaluru",
                "12.9352000", "77.6245000",
                "Rohan Mehta", "+919900112233", "Ring doorbell twice, leave at reception",
                "All American Cheeseburger x2, Peri Peri Fries x1", 3,
                "640.00", "4.60", 22, "85.00", true,
                OrderStatus.ASSIGNED, partner, null, null, null);

        Order assign2 = createOrder(
                "DL-SWG-8824", PlatformName.SWIGGY,
                "Third Wave Coffee Roasters", "12th Main Rd, HAL 2nd Stage, Bengaluru",
                "12.9702000", "77.6388000",
                "18, Domlur Layout, 2nd Stage, Bengaluru",
                "12.9610000", "77.6387000",
                "Ananya Iyer", "+919845012345", "Call upon arrival at main gate",
                "Iced Latte x2, Almond Croissant x2", 4,
                "780.00", "2.40", 15, "65.00", true,
                OrderStatus.ASSIGNED, partner, null, null, null);

        Order assign3 = createOrder(
                "DL-AMZ-7710", PlatformName.AMAZON,
                "Amazon Fresh Hub – HSR", "27th Main Rd, HSR Layout Sector 1, Bengaluru",
                "12.9121000", "77.6446000",
                "B-404, Prestige Residency, Bellandur, Bengaluru",
                "12.9279000", "77.6762000",
                "Vikram Nair", "+919731098765", "OTP / confirmation code required at drop-off",
                "Organic Grocery Crate (5 items)", 5,
                "1420.00", "5.20", 26, "110.00", true,
                OrderStatus.ASSIGNED, partner, null, null, null);

        orderRepository.saveAll(List.of(assign1, assign2, assign3));

        for (Order o : List.of(assign1, assign2, assign3)) {
            OrderAssignment oa = new OrderAssignment();
            oa.setOrder(o);
            oa.setPartner(partner);
            oa.setAssignmentStatus(AssignmentStatus.PENDING);
            oa.setAssignedAt(now.minusMinutes(6));
            assignmentRepository.save(oa);

            OrderStatusHistory hist = new OrderStatusHistory();
            hist.setOrder(o);
            hist.setChangedByUser(partnerUser);
            hist.setFromStatus(null);
            hist.setToStatus(OrderStatus.ASSIGNED);
            hist.setNote("Assignment dispatched from " + o.getPlatform());
            hist.setChangedAt(now.minusMinutes(6));
            statusHistoryRepository.save(hist);
        }

        // Historical completed & payout records
        Payout paidPayout = new Payout();
        paidPayout.setPartner(partner);
        paidPayout.setPayoutReference("PAY-2026-W47");
        paidPayout.setPeriodStart(LocalDate.now().minusDays(13));
        paidPayout.setPeriodEnd(LocalDate.now().minusDays(7));
        paidPayout.setTotalAmount(new BigDecimal("1840.00"));
        paidPayout.setPayoutStatus(PayoutStatus.PAID);
        paidPayout.setPaymentMethod("UPI / Bank Transfer •••• 4821");
        paidPayout.setPaidAt(now.minusDays(6));
        paidPayout = payoutRepository.save(paidPayout);

        Payout currentPayout = new Payout();
        currentPayout.setPartner(partner);
        currentPayout.setPayoutReference("PAY-2026-W48");
        currentPayout.setPeriodStart(LocalDate.now().minusDays(6));
        currentPayout.setPeriodEnd(LocalDate.now());
        currentPayout.setTotalAmount(new BigDecimal("355.00"));
        currentPayout.setPayoutStatus(PayoutStatus.PROCESSING);
        currentPayout.setPaymentMethod("UPI / Bank Transfer •••• 4821");
        currentPayout = payoutRepository.save(currentPayout);

        Order doneToday = createOrder(
                "DL-ZMT-8990", PlatformName.ZOMATO,
                "Meghana Foods", "Residency Rd, Bengaluru",
                "12.9716000", "77.6070000",
                "Richmond Circle Apartments, Bengaluru",
                "12.9660000", "77.5990000",
                "Karan Patel", "+919811223344", "Delivered at door",
                "Chicken Dum Biryani x2", 2,
                "720.00", "3.10", 18, "75.00", true,
                OrderStatus.DELIVERED, partner,
                now.minusHours(3), now.minusHours(2).minusMinutes(45), now.minusHours(2).minusMinutes(20));

        Order doneTwoDaysAgo = createOrder(
                "DL-SWG-8755", PlatformName.SWIGGY,
                "Corner House Ice Cream", "St Marks Rd, Bengaluru",
                "12.9735000", "77.6012000",
                "Ulsoor Lake View, Bengaluru",
                "12.9810000", "77.6200000",
                "Sneha Rao", "+919822334455", "Handed to customer",
                "Death By Chocolate x2", 2,
                "490.00", "4.30", 20, "95.00", false,
                OrderStatus.DELIVERED, partner,
                now.minusDays(2).minusHours(4), now.minusDays(2).minusHours(3).minusMinutes(40), now.minusDays(2).minusHours(3));

        Order doneFourDaysAgo = createOrder(
                "DL-AMZ-7592", PlatformName.AMAZON,
                "Amazon Hub – MG Road", "MG Road Metro Plaza, Bengaluru",
                "12.9756000", "77.6066000",
                "Frazer Town, Mosque Rd, Bengaluru",
                "12.9968000", "77.6140000",
                "David D'Souza", "+919833445566", "Signed delivery confirmation",
                "Electronics Parcel x1", 1,
                "2499.00", "4.90", 24, "120.00", true,
                OrderStatus.DELIVERED, partner,
                now.minusDays(4).minusHours(5), now.minusDays(4).minusHours(4).minusMinutes(40), now.minusDays(4).minusHours(4));

        Order rejectedOrder = createOrder(
                "DL-SWG-8601", PlatformName.SWIGGY,
                "Rameshwaram Cafe", "Brookefield, Bengaluru",
                "12.9655000", "77.7179000",
                "Whitefield Main Rd, Bengaluru",
                "12.9698000", "77.7500000",
                "Meera Krishnan", "+919844556677", "",
                "Ghee Podi Idli x3", 3,
                "320.00", "11.40", 38, "90.00", false,
                OrderStatus.REJECTED, partner,
                null, null, null);

        doneToday.setExpectedDeliveryAt(now.minusHours(2).minusMinutes(27));
        doneToday.setTimingStatus(TimingStatus.BEFORE_TIME);
        doneToday.setTimingVarianceMin(7);
        doneToday.setTipAmount(new BigDecimal("25.00"));

        doneTwoDaysAgo.setExpectedDeliveryAt(now.minusDays(2).minusHours(3).minusMinutes(1));
        doneTwoDaysAgo.setTimingStatus(TimingStatus.ON_TIME);
        doneTwoDaysAgo.setTimingVarianceMin(1);
        doneTwoDaysAgo.setTipAmount(new BigDecimal("15.00"));

        doneFourDaysAgo.setExpectedDeliveryAt(now.minusDays(4).minusHours(4).minusMinutes(6));
        doneFourDaysAgo.setTimingStatus(TimingStatus.AFTER_TIME);
        doneFourDaysAgo.setTimingVarianceMin(-6);
        doneFourDaysAgo.setTipAmount(BigDecimal.ZERO);

        orderRepository.saveAll(List.of(doneToday, doneTwoDaysAgo, doneFourDaysAgo, rejectedOrder));

        earningRepository.saveAll(List.of(
                createEarning(partner, doneToday, currentPayout, "75.00", "15.00", "10.00",
                        now.minusHours(2).minusMinutes(20), "Zomato delivery DL-ZMT-8990 (BEFORE_TIME)"),
                createEarning(partner, doneTwoDaysAgo, currentPayout, "95.00", "15.00", "0.00",
                        now.minusDays(2).minusHours(3), "Swiggy delivery DL-SWG-8755 (ON_TIME)"),
                createEarning(partner, doneFourDaysAgo, currentPayout, "120.00", "15.00", "10.00",
                        now.minusDays(4).minusHours(4), "Amazon delivery DL-AMZ-7592 (AFTER_TIME)")
        ));

        seedReviewsComplaintsAndWallet(partner, doneToday, doneTwoDaysAgo, doneFourDaysAgo, now);
    }

    private void seedReviewsComplaintsAndWallet(
            DeliveryPartner partner, Order doneToday, Order doneTwoDaysAgo, Order doneFourDaysAgo, LocalDateTime now) {
        OrderReview r1 = new OrderReview();
        r1.setOrder(doneToday);
        r1.setPartner(partner);
        r1.setCustomerName(doneToday.getCustomerName());
        r1.setPlatform(doneToday.getPlatform());
        r1.setRating(5);
        r1.setComment("Delivered 7 minutes before time! Food arrived piping hot and well packed.");
        r1.setReviewedAt(now.minusHours(2));

        OrderReview r2 = new OrderReview();
        r2.setOrder(doneTwoDaysAgo);
        r2.setPartner(partner);
        r2.setCustomerName(doneTwoDaysAgo.getCustomerName());
        r2.setPlatform(doneTwoDaysAgo.getPlatform());
        r2.setRating(5);
        r2.setComment("Right on time and very polite at the gate.");
        r2.setReviewedAt(now.minusDays(2).minusHours(2));

        OrderReview r3 = new OrderReview();
        r3.setOrder(doneFourDaysAgo);
        r3.setPartner(partner);
        r3.setCustomerName(doneFourDaysAgo.getCustomerName());
        r3.setPlatform(doneFourDaysAgo.getPlatform());
        r3.setRating(4);
        r3.setComment("Package arrived slightly after expected slot due to rain traffic, parcel intact.");
        r3.setReviewedAt(now.minusDays(4).minusHours(3));

        orderReviewRepository.saveAll(List.of(r1, r2, r3));

        // Seed Wallet Account & Ledger
        WalletAccount wallet = new WalletAccount();
        wallet.setPartner(partner);
        wallet.setAvailableBalance(new BigDecimal("1895.00"));
        wallet.setPendingBalance(new BigDecimal("100.00"));
        wallet.setTotalEarned(new BigDecimal("2195.00"));
        wallet.setTotalDeductions(new BigDecimal("0.00"));
        wallet.setTotalWithdrawn(new BigDecimal("300.00"));
        wallet.setPayoutAccountLabel("UPI / Bank Account •••• 4821");
        wallet = walletAccountRepository.save(wallet);

        WalletTransaction wt1 = createWalletTx(wallet, partner, doneFourDaysAgo, null,
                "ERN-SEED-001", "ORDER_EARNING", "CREDIT", "145.00", "145.00",
                null, "Amazon order DL-AMZ-7592 (AFTER_TIME)", now.minusDays(4).minusHours(4));
        WalletTransaction wt2 = createWalletTx(wallet, partner, doneTwoDaysAgo, null,
                "ERN-SEED-002", "ORDER_EARNING", "CREDIT", "110.00", "2055.00",
                null, "Swiggy order DL-SWG-8755 (ON_TIME)", now.minusDays(2).minusHours(3));
        WalletTransaction wt3 = createWalletTx(wallet, partner, doneTwoDaysAgo, null,
                "TIP-SEED-003", "TIP", "CREDIT", "40.00", "2095.00",
                null, "Customer tips credited (DL-ZMT-8990 & DL-SWG-8755)", now.minusHours(3));
        WalletTransaction wt4 = createWalletTx(wallet, partner, null, null,
                "WDR-SEED-004", "WITHDRAWAL", "DEBIT", "300.00", "1795.00",
                "UPI •••• 4821", "Instant UPI withdrawal to linked bank", now.minusDays(1));
        WalletTransaction wt5 = createWalletTx(wallet, partner, doneToday, null,
                "ERN-SEED-005", "ORDER_EARNING", "CREDIT", "100.00", "1895.00",
                null, "Zomato order DL-ZMT-8990 (BEFORE_TIME)", now.minusHours(2).minusMinutes(20));

        walletTransactionRepository.saveAll(List.of(wt1, wt2, wt3, wt4, wt5));

        // Seed Escalated Complaint + Analyzing Complaint
        problemCatalogRepository.findByCode("MISSING_ITEMS").ifPresent(missingItems -> {
            Complaint escalated = new Complaint();
            escalated.setComplaintNumber("CMP-2026-101");
            escalated.setOrder(doneTwoDaysAgo);
            escalated.setPartner(partner);
            escalated.setProblem(missingItems);
            escalated.setCategory(missingItems.getCategory());
            escalated.setRaisedByRole("CUSTOMER");
            escalated.setCustomerName(doneTwoDaysAgo.getCustomerName());
            escalated.setOrderCondition("DELIVERED");
            escalated.setDescription("Customer reported 1 extra fudge topping cup was missing from the sealed bag.");
            escalated.setWorkflowStage(ComplaintStage.ESCALATED_TO_PARTNER);
            escalated.setCompanyAnalysisNotes("Verified merchant packing receipt and dispatch weight; escalated to partner for confirmation.");
            escalated.setAuthorityEscalatedBy("Priya Menon (Quality Authority)");
            escalated.setAuthorityNotes("Please coordinate with customer via Chat or Call to confirm sealed bag handoff.");
            escalated.setSalaryImpactType(missingItems.getSalaryImpactType());
            escalated.setSalaryImpactAmount(missingItems.getDefaultImpactAmount());
            escalated.setEscalatedAt(now.minusHours(1));
            escalated = complaintRepository.save(escalated);

            ComplaintMessage m1 = new ComplaintMessage();
            m1.setComplaint(escalated);
            m1.setSenderRole("CUSTOMER");
            m1.setSenderName(doneTwoDaysAgo.getCustomerName());
            m1.setChannelType("CHAT");
            m1.setMessageText("The main ice cream jar was inside, but the extra fudge cup was missing.");
            m1.setSentAt(now.minusHours(2));

            ComplaintMessage m2 = new ComplaintMessage();
            m2.setComplaint(escalated);
            m2.setSenderRole("AUTHORITY");
            m2.setSenderName("Priya Menon (Quality Authority)");
            m2.setChannelType("CHAT");
            m2.setMessageText("Escalated to Delivery Partner Arjun Sharma. Confirm if bag seal was intact at pickup.");
            m2.setSentAt(now.minusHours(1));

            complaintMessageRepository.saveAll(List.of(m1, m2));
        });

        problemCatalogRepository.findByCode("DELIVERY_DELAYED").ifPresent(delayed -> {
            Complaint analyzing = new Complaint();
            analyzing.setComplaintNumber("CMP-2026-102");
            analyzing.setOrder(doneFourDaysAgo);
            analyzing.setPartner(partner);
            analyzing.setProblem(delayed);
            analyzing.setCategory(delayed.getCategory());
            analyzing.setRaisedByRole("CUSTOMER");
            analyzing.setCustomerName(doneFourDaysAgo.getCustomerName());
            analyzing.setOrderCondition("DELIVERED_AFTER_TIME");
            analyzing.setDescription("Delivery arrived 6 minutes after expected ETA.");
            analyzing.setWorkflowStage(ComplaintStage.COMPANY_ANALYZING);
            analyzing.setCompanyAnalysisNotes("Checking weather and traffic logs on MG Road corridor before authority decision.");
            analyzing.setSalaryImpactType(delayed.getSalaryImpactType());
            analyzing.setSalaryImpactAmount(delayed.getDefaultImpactAmount());
            complaintRepository.save(analyzing);
        });
    }

    private WalletTransaction createWalletTx(
            WalletAccount wallet, DeliveryPartner partner, Order order, Complaint complaint,
            String ref, String type, String dir, String amount, String balAfter,
            String dest, String desc, LocalDateTime occurredAt) {
        WalletTransaction tx = new WalletTransaction();
        tx.setWallet(wallet);
        tx.setPartner(partner);
        tx.setOrder(order);
        tx.setComplaint(complaint);
        tx.setTxReference(ref);
        tx.setTxType(type);
        tx.setDirection(dir);
        tx.setAmount(new BigDecimal(amount));
        tx.setBalanceAfter(new BigDecimal(balAfter));
        tx.setStatus("COMPLETED");
        tx.setDestination(dest);
        tx.setDescription(desc);
        tx.setOccurredAt(occurredAt);
        return tx;
    }

    private void seedShifts(DeliveryPartner partner, LocalDateTime now) {
        Shift scheduled = new Shift();
        scheduled.setPartner(partner);
        scheduled.setShiftTitle("Evening Peak Slot (Indiranagar)");
        scheduled.setScheduledStart(now.plusHours(1));
        scheduled.setScheduledEnd(now.plusHours(5));
        scheduled.setStatus(ShiftStatus.SCHEDULED);
        scheduled.setNotes("High demand dinner window");

        Shift past1 = new Shift();
        past1.setPartner(partner);
        past1.setShiftTitle("Morning Express Slot");
        past1.setScheduledStart(now.minusDays(1).withHour(9).withMinute(0));
        past1.setScheduledEnd(now.minusDays(1).withHour(13).withMinute(0));
        past1.setActualStart(now.minusDays(1).withHour(9).withMinute(4));
        past1.setActualEnd(now.minusDays(1).withHour(13).withMinute(12));
        past1.setWorkingMinutes(248);
        past1.setStatus(ShiftStatus.COMPLETED);
        past1.setNotes("Completed smoothly");

        Shift past2 = new Shift();
        past2.setPartner(partner);
        past2.setShiftTitle("Weekend Dinner Rush");
        past2.setScheduledStart(now.minusDays(3).withHour(18).withMinute(0));
        past2.setScheduledEnd(now.minusDays(3).withHour(22).withMinute(0));
        past2.setActualStart(now.minusDays(3).withHour(18).withMinute(0));
        past2.setActualEnd(now.minusDays(3).withHour(22).withMinute(20));
        past2.setWorkingMinutes(260);
        past2.setStatus(ShiftStatus.COMPLETED);
        past2.setNotes("Peak incentive unlocked");

        shiftRepository.saveAll(List.of(scheduled, past1, past2));
    }

    private void seedNotificationsAndSupport(User partnerUser, LocalDateTime now) {
        Notification n1 = new Notification();
        n1.setUser(partnerUser);
        n1.setCategory(NotificationCategory.NEW_ORDER);
        n1.setTitle("3 New Delivery Assignments");
        n1.setMessage("Zomato, Swiggy, and Amazon orders are waiting in your queue.");
        n1.setIsRead(false);

        Notification n2 = new Notification();
        n2.setUser(partnerUser);
        n2.setCategory(NotificationCategory.PAYMENT);
        n2.setTitle("Weekly Payout Processed");
        n2.setMessage("Payout PAY-2026-W47 (₹1,840) was transferred to your linked bank account.");
        n2.setIsRead(false);

        Notification n3 = new Notification();
        n3.setUser(partnerUser);
        n3.setCategory(NotificationCategory.SHIFT);
        n3.setTitle("Evening Peak Slot Scheduled");
        n3.setMessage("Your Evening Peak Slot (Indiranagar) starts soon. Start shift to log working hours.");
        n3.setIsRead(true);
        n3.setReadAt(now.minusHours(1));

        notificationRepository.saveAll(List.of(n1, n2, n3));

        SupportTicket ticket = new SupportTicket();
        ticket.setUser(partnerUser);
        ticket.setTicketNumber("TKT-DL1001");
        ticket.setCategory("Payouts");
        ticket.setSubject("Verify UPI settlement reference for last week");
        ticket.setDescription("Need confirmation of bank UTR number for weekly payout PAY-2026-W47.");
        ticket.setPriority(TicketPriority.LOW);
        ticket.setStatus(TicketStatus.RESOLVED);
        ticket.setResolutionNotes("Settled via NEFT/UPI batch #482190. Reflected in My Earnings > Payouts.");
        supportTicketRepository.save(ticket);
    }

    private Order createOrder(
            String code, PlatformName platform,
            String pickupName, String pickupAddr, String pLat, String pLng,
            String dropoffAddr, String dLat, String dLng,
            String custName, String custPhone, String custNotes,
            String items, int count, String value, String distKm, int durMin, String earn,
            boolean proofRequired, OrderStatus status, DeliveryPartner partner,
            LocalDateTime acceptedAt, LocalDateTime pickedUpAt, LocalDateTime completedAt) {
        Order o = new Order();
        o.setOrderCode(code);
        o.setPlatform(platform);
        o.setPickupName(pickupName);
        o.setPickupAddress(pickupAddr);
        o.setPickupLat(new BigDecimal(pLat));
        o.setPickupLng(new BigDecimal(pLng));
        o.setDropoffAddress(dropoffAddr);
        o.setDropoffLat(new BigDecimal(dLat));
        o.setDropoffLng(new BigDecimal(dLng));
        o.setCustomerName(custName);
        o.setCustomerPhone(custPhone);
        o.setCustomerNotes(custNotes);
        o.setOrderItemsSummary(items);
        o.setItemCount(count);
        o.setOrderValue(new BigDecimal(value));
        o.setEstimatedDistanceKm(new BigDecimal(distKm));
        o.setEstimatedDurationMin(durMin);
        o.setEstimatedEarnings(new BigDecimal(earn));
        o.setProofRequired(proofRequired);
        o.setStatus(status);
        o.setAssignedPartner(partner);
        o.setAcceptedAt(acceptedAt);
        o.setPickedUpAt(pickedUpAt);
        o.setCompletedAt(completedAt);
        return o;
    }

    private Earning createEarning(
            DeliveryPartner partner, Order order, Payout payout,
            String base, String incentive, String bonus,
            LocalDateTime earnedAt, String description) {
        Earning e = new Earning();
        e.setPartner(partner);
        e.setOrder(order);
        e.setPayout(payout);
        e.setEarningType(EarningType.DELIVERY_FEE);
        e.setBaseAmount(new BigDecimal(base));
        e.setIncentiveAmount(new BigDecimal(incentive));
        e.setBonusAmount(new BigDecimal(bonus));
        e.setTotalAmount(e.getBaseAmount().add(e.getIncentiveAmount()).add(e.getBonusAmount()));
        e.setEarnedAt(earnedAt);
        e.setDescription(description);
        return e;
    }
}
