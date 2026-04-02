package com.lsft.config;

import com.lsft.entity.*;
import com.lsft.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepo;
    private final LoanProductRepository productRepo;
    private final LoanApplicationRepository applicationRepo;
    private final LoanAccountRepository accountRepo;
    private final RepaymentScheduleRepository scheduleRepo;
    private final RepaymentRecordRepository repaymentRepo;
    private final RiskAssessmentRepository riskRepo;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Initializing test data...");
        List<Customer> customers = initCustomers();
        List<LoanProduct> products = initProducts();
        List<LoanApplication> applications = initApplications(customers, products);
        List<RiskAssessment> risks = initRiskAssessments(applications);
        List<LoanAccount> accounts = initAccounts(applications);
        initSchedules(accounts);
        initRepayments(accounts);
        log.info("Test data initialized: {} customers, {} products, {} applications, {} accounts",
                customers.size(), products.size(), applications.size(), accounts.size());
    }

    private List<Customer> initCustomers() {
        List<Customer> list = new ArrayList<>();
        // Grade A customers - high credit score
        list.add(customerRepo.save(Customer.builder()
                .name("Zhang Wei").phone("13800000001").email("zhangwei@example.com")
                .creditScore(850).monthlyIncome(bd("25000")).existingMonthlyDebt(bd("2000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("A").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Li Na").phone("13800000002").email("lina@example.com")
                .creditScore(820).monthlyIncome(bd("30000")).existingMonthlyDebt(bd("1500"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("A").build()));
        // Grade B customers
        list.add(customerRepo.save(Customer.builder()
                .name("Wang Fang").phone("13800000003").email("wangfang@example.com")
                .creditScore(750).monthlyIncome(bd("18000")).existingMonthlyDebt(bd("3000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.SELF_EMPLOYED)
                .riskGrade("B").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Liu Yang").phone("13800000004").email("liuyang@example.com")
                .creditScore(720).monthlyIncome(bd("20000")).existingMonthlyDebt(bd("2500"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("B").build()));
        // Grade C customers
        list.add(customerRepo.save(Customer.builder()
                .name("Chen Jing").phone("13800000005").email("chenjing@example.com")
                .creditScore(650).monthlyIncome(bd("12000")).existingMonthlyDebt(bd("2000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("C").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Zhao Lei").phone("13800000006").email("zhaolei@example.com")
                .creditScore(620).monthlyIncome(bd("15000")).existingMonthlyDebt(bd("3500"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.FREELANCE)
                .riskGrade("C").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Wu Mei").phone("13800000007").email("wumei@example.com")
                .creditScore(600).monthlyIncome(bd("10000")).existingMonthlyDebt(bd("1500"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.SELF_EMPLOYED)
                .riskGrade("C").build()));
        // Grade D customers
        list.add(customerRepo.save(Customer.builder()
                .name("Sun Tao").phone("13800000008").email("suntao@example.com")
                .creditScore(520).monthlyIncome(bd("8000")).existingMonthlyDebt(bd("2000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("D").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Zhou Xin").phone("13800000009").email("zhouxin@example.com")
                .creditScore(490).monthlyIncome(bd("9000")).existingMonthlyDebt(bd("3000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.FREELANCE)
                .riskGrade("D").build()));
        // Grade E customers
        list.add(customerRepo.save(Customer.builder()
                .name("Xu Hua").phone("13800000010").email("xuhua@example.com")
                .creditScore(400).monthlyIncome(bd("5000")).existingMonthlyDebt(bd("2000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.UNEMPLOYED)
                .riskGrade("E").build()));
        // BLACKLISTED customer
        list.add(customerRepo.save(Customer.builder()
                .name("Qian Ming").phone("13800000011").email("qianming@example.com")
                .creditScore(350).monthlyIncome(bd("4000")).existingMonthlyDebt(bd("1000"))
                .status(Customer.CustomerStatus.BLACKLISTED).employmentType(Customer.EmploymentType.UNEMPLOYED)
                .riskGrade("E").build()));
        // FROZEN customer
        list.add(customerRepo.save(Customer.builder()
                .name("He Lan").phone("13800000012").email("helan@example.com")
                .creditScore(580).monthlyIncome(bd("11000")).existingMonthlyDebt(bd("2000"))
                .status(Customer.CustomerStatus.FROZEN).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("C").build()));
        // More ACTIVE customers
        list.add(customerRepo.save(Customer.builder()
                .name("Luo Bin").phone("13800000013").email("luobin@example.com")
                .creditScore(780).monthlyIncome(bd("22000")).existingMonthlyDebt(bd("4000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("B").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Gao Yan").phone("13800000014").email("gaoyan@example.com")
                .creditScore(690).monthlyIncome(bd("14000")).existingMonthlyDebt(bd("2500"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.SELF_EMPLOYED)
                .riskGrade("C").build()));
        list.add(customerRepo.save(Customer.builder()
                .name("Pan Yu").phone("13800000015").email("panyu@example.com")
                .creditScore(800).monthlyIncome(bd("28000")).existingMonthlyDebt(bd("3000"))
                .status(Customer.CustomerStatus.ACTIVE).employmentType(Customer.EmploymentType.EMPLOYED)
                .riskGrade("A").build()));
        return list;
    }

    private List<LoanProduct> initProducts() {
        List<LoanProduct> list = new ArrayList<>();
        list.add(productRepo.save(LoanProduct.builder()
                .name("Personal Consumer Loan").type(LoanProduct.ProductType.CONSUMER)
                .annualInterestRate(bd4("0.0688")).minAmount(bd("5000")).maxAmount(bd("200000"))
                .minTermMonths(6).maxTermMonths(60).status(LoanProduct.ProductStatus.ACTIVE)
                .description("General personal consumer loan").build()));
        list.add(productRepo.save(LoanProduct.builder()
                .name("Home Mortgage").type(LoanProduct.ProductType.MORTGAGE)
                .annualInterestRate(bd4("0.0488")).minAmount(bd("200000")).maxAmount(bd("5000000"))
                .minTermMonths(60).maxTermMonths(360).status(LoanProduct.ProductStatus.ACTIVE)
                .description("Home purchase mortgage loan").build()));
        list.add(productRepo.save(LoanProduct.builder()
                .name("SME Business Loan").type(LoanProduct.ProductType.BUSINESS)
                .annualInterestRate(bd4("0.0788")).minAmount(bd("50000")).maxAmount(bd("2000000"))
                .minTermMonths(12).maxTermMonths(84).status(LoanProduct.ProductStatus.ACTIVE)
                .description("Small and medium enterprise loan").build()));
        list.add(productRepo.save(LoanProduct.builder()
                .name("Auto Loan").type(LoanProduct.ProductType.AUTO)
                .annualInterestRate(bd4("0.0588")).minAmount(bd("30000")).maxAmount(bd("500000"))
                .minTermMonths(12).maxTermMonths(60).status(LoanProduct.ProductStatus.ACTIVE)
                .description("Vehicle purchase financing").build()));
        list.add(productRepo.save(LoanProduct.builder()
                .name("Emergency Microloan").type(LoanProduct.ProductType.EMERGENCY)
                .annualInterestRate(bd4("0.1200")).minAmount(bd("1000")).maxAmount(bd("20000"))
                .minTermMonths(3).maxTermMonths(12).status(LoanProduct.ProductStatus.ACTIVE)
                .description("Quick emergency cash loan").build()));
        list.add(productRepo.save(LoanProduct.builder()
                .name("Premium Consumer Loan").type(LoanProduct.ProductType.CONSUMER)
                .annualInterestRate(bd4("0.0568")).minAmount(bd("50000")).maxAmount(bd("500000"))
                .minTermMonths(12).maxTermMonths(60).status(LoanProduct.ProductStatus.ACTIVE)
                .description("Premium consumer loan for high-credit customers").build()));
        // INACTIVE products
        list.add(productRepo.save(LoanProduct.builder()
                .name("Old Business Loan").type(LoanProduct.ProductType.BUSINESS)
                .annualInterestRate(bd4("0.0988")).minAmount(bd("10000")).maxAmount(bd("500000"))
                .minTermMonths(6).maxTermMonths(60).status(LoanProduct.ProductStatus.INACTIVE)
                .description("Discontinued business loan product").build()));
        list.add(productRepo.save(LoanProduct.builder()
                .name("Legacy Auto Loan").type(LoanProduct.ProductType.AUTO)
                .annualInterestRate(bd4("0.0788")).minAmount(bd("20000")).maxAmount(bd("300000"))
                .minTermMonths(12).maxTermMonths(48).status(LoanProduct.ProductStatus.INACTIVE)
                .description("Discontinued auto loan product").build()));
        return list;
    }

    private List<LoanApplication> initApplications(List<Customer> c, List<LoanProduct> p) {
        List<LoanApplication> list = new ArrayList<>();
        // DRAFT
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(0)).product(p.get(0)).requestedAmount(bd("50000")).termMonths(24)
                .status(LoanApplication.ApplicationStatus.DRAFT).purpose("Home renovation")
                .build()));
        // SUBMITTED
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(1)).product(p.get(0)).requestedAmount(bd("80000")).termMonths(36)
                .status(LoanApplication.ApplicationStatus.SUBMITTED).purpose("Education expenses")
                .submittedAt(LocalDateTime.now().minusDays(8))
                .build()));
        // UNDER_REVIEW
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(2)).product(p.get(2)).requestedAmount(bd("200000")).termMonths(36)
                .status(LoanApplication.ApplicationStatus.UNDER_REVIEW).purpose("Business expansion")
                .submittedAt(LocalDateTime.now().minusDays(6))
                .build()));
        // APPROVED
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(3)).product(p.get(0)).requestedAmount(bd("60000")).termMonths(24)
                .status(LoanApplication.ApplicationStatus.APPROVED).purpose("Medical expenses")
                .approvedAmount(bd("60000")).approvedRate(bd4("0.0688"))
                .submittedAt(LocalDateTime.now().minusDays(20))
                .decidedAt(LocalDateTime.now().minusDays(18))
                .build()));
        // REJECTED
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(9)).product(p.get(0)).requestedAmount(bd("100000")).termMonths(48)
                .status(LoanApplication.ApplicationStatus.REJECTED).purpose("Investment")
                .rejectionReason("Credit score too low")
                .submittedAt(LocalDateTime.now().minusDays(15))
                .decidedAt(LocalDateTime.now().minusDays(13))
                .build()));
        // DISBURSED (4 of these - will become loan accounts)
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(0)).product(p.get(0)).requestedAmount(bd("100000")).termMonths(24)
                .status(LoanApplication.ApplicationStatus.DISBURSED).purpose("Car purchase")
                .approvedAmount(bd("100000")).approvedRate(bd4("0.0688"))
                .submittedAt(LocalDateTime.now().minusMonths(6))
                .decidedAt(LocalDateTime.now().minusMonths(6).plusDays(2))
                .build()));
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(1)).product(p.get(1)).requestedAmount(bd("800000")).termMonths(120)
                .status(LoanApplication.ApplicationStatus.DISBURSED).purpose("Home purchase")
                .approvedAmount(bd("800000")).approvedRate(bd4("0.0488"))
                .submittedAt(LocalDateTime.now().minusMonths(12))
                .decidedAt(LocalDateTime.now().minusMonths(12).plusDays(3))
                .build()));
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(4)).product(p.get(0)).requestedAmount(bd("30000")).termMonths(12)
                .status(LoanApplication.ApplicationStatus.DISBURSED).purpose("Medical treatment")
                .approvedAmount(bd("30000")).approvedRate(bd4("0.0788"))
                .submittedAt(LocalDateTime.now().minusMonths(3))
                .decidedAt(LocalDateTime.now().minusMonths(3).plusDays(1))
                .build()));
        // OVERDUE account - old disbursed application
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(7)).product(p.get(4)).requestedAmount(bd("15000")).termMonths(6)
                .status(LoanApplication.ApplicationStatus.DISBURSED).purpose("Emergency")
                .approvedAmount(bd("15000")).approvedRate(bd4("0.1200"))
                .submittedAt(LocalDateTime.now().minusMonths(8))
                .decidedAt(LocalDateTime.now().minusMonths(8).plusDays(1))
                .build()));
        // More applications for stats variety
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(5)).product(p.get(3)).requestedAmount(bd("150000")).termMonths(48)
                .status(LoanApplication.ApplicationStatus.REJECTED).purpose("Vehicle")
                .rejectionReason("Debt-to-income ratio too high")
                .submittedAt(LocalDateTime.now().minusDays(30))
                .decidedAt(LocalDateTime.now().minusDays(28))
                .build()));
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(12)).product(p.get(2)).requestedAmount(bd("500000")).termMonths(60)
                .status(LoanApplication.ApplicationStatus.APPROVED).purpose("Business startup")
                .approvedAmount(bd("450000")).approvedRate(bd4("0.0788"))
                .submittedAt(LocalDateTime.now().minusDays(5))
                .decidedAt(LocalDateTime.now().minusDays(3))
                .build()));
        list.add(applicationRepo.save(LoanApplication.builder()
                .customer(c.get(14)).product(p.get(5)).requestedAmount(bd("200000")).termMonths(36)
                .status(LoanApplication.ApplicationStatus.UNDER_REVIEW).purpose("Investment")
                .submittedAt(LocalDateTime.now().minusDays(2))
                .build()));
        return list;
    }

    private List<RiskAssessment> initRiskAssessments(List<LoanApplication> apps) {
        List<RiskAssessment> list = new ArrayList<>();
        // Risk assessments corresponding to each application
        double[] scores = {85.0, 82.0, 68.0, 71.0, 32.0, 88.0, 84.0, 55.0, 38.0, 45.0, 75.0, 79.0};
        String[] grades = {"A","A","B","B","E","A","A","C","D","D","B","B"};
        boolean[] fraudFlags = {false,false,false,false,true,false,false,false,false,false,false,false};
        for (int i = 0; i < apps.size(); i++) {
            list.add(riskRepo.save(RiskAssessment.builder()
                    .application(apps.get(i))
                    .riskScore(new BigDecimal(scores[i]))
                    .riskGrade(grades[i])
                    .recommendedRate(bd4("0.0688"))
                    .recommendedAmount(apps.get(i).getRequestedAmount())
                    .dtiRatio(new BigDecimal("0.35"))
                    .fraudFlag(fraudFlags[i])
                    .assessmentNotes("Automated risk assessment")
                    .build()));
        }
        return list;
    }

    private List<LoanAccount> initAccounts(List<LoanApplication> apps) {
        List<LoanAccount> list = new ArrayList<>();
        // Applications at index 5,6,7 are DISBURSED (index 5=100k/24m, 6=800k/120m, 7=30k/12m)
        // Application at index 8 is the OVERDUE one (15k/6m)

        // Account 1: 100000, 24 months, ACTIVE
        LoanApplication app1 = apps.get(5);
        BigDecimal emi1 = calculateEMI(bd("100000"), bd4("0.0688"), 24);
        LoanAccount acc1 = accountRepo.save(LoanAccount.builder()
                .application(app1).principalAmount(bd("100000"))
                .annualInterestRate(bd4("0.0688")).termMonths(24)
                .monthlyPayment(emi1)
                .outstandingPrincipal(bd("70000"))  // partially paid
                .startDate(LocalDate.now().minusMonths(6))
                .endDate(LocalDate.now().minusMonths(6).plusMonths(24))
                .nextPaymentDate(LocalDate.now().plusDays(5))
                .status(LoanAccount.AccountStatus.ACTIVE).build());
        list.add(acc1);

        // Account 2: 800000, 120 months, ACTIVE
        LoanApplication app2 = apps.get(6);
        BigDecimal emi2 = calculateEMI(bd("800000"), bd4("0.0488"), 120);
        LoanAccount acc2 = accountRepo.save(LoanAccount.builder()
                .application(app2).principalAmount(bd("800000"))
                .annualInterestRate(bd4("0.0488")).termMonths(120)
                .monthlyPayment(emi2)
                .outstandingPrincipal(bd("720000"))
                .startDate(LocalDate.now().minusMonths(12))
                .endDate(LocalDate.now().minusMonths(12).plusMonths(120))
                .nextPaymentDate(LocalDate.now().plusDays(10))
                .status(LoanAccount.AccountStatus.ACTIVE).build());
        list.add(acc2);

        // Account 3: 30000, 12 months, ACTIVE
        LoanApplication app3 = apps.get(7);
        BigDecimal emi3 = calculateEMI(bd("30000"), bd4("0.0788"), 12);
        LoanAccount acc3 = accountRepo.save(LoanAccount.builder()
                .application(app3).principalAmount(bd("30000"))
                .annualInterestRate(bd4("0.0788")).termMonths(12)
                .monthlyPayment(emi3)
                .outstandingPrincipal(bd("10000"))
                .startDate(LocalDate.now().minusMonths(3))
                .endDate(LocalDate.now().minusMonths(3).plusMonths(12))
                .nextPaymentDate(LocalDate.now().plusDays(3))
                .status(LoanAccount.AccountStatus.ACTIVE).build());
        list.add(acc3);

        // Account 4: OVERDUE 15000, 6 months
        LoanApplication app4 = apps.get(8);
        BigDecimal emi4 = calculateEMI(bd("15000"), bd4("0.1200"), 6);
        LoanAccount acc4 = accountRepo.save(LoanAccount.builder()
                .application(app4).principalAmount(bd("15000"))
                .annualInterestRate(bd4("0.1200")).termMonths(6)
                .monthlyPayment(emi4)
                .outstandingPrincipal(bd("8000"))
                .startDate(LocalDate.now().minusMonths(8))
                .endDate(LocalDate.now().minusMonths(8).plusMonths(6))
                .nextPaymentDate(LocalDate.now().minusDays(30))  // overdue
                .status(LoanAccount.AccountStatus.OVERDUE).build());
        list.add(acc4);

        // Account 5: 60000, 24 months, ACTIVE (from apps.get(3) APPROVED)
        LoanApplication app5 = apps.get(3);
        BigDecimal emi5 = calculateEMI(bd("60000"), bd4("0.0688"), 24);
        LoanAccount acc5 = accountRepo.save(LoanAccount.builder()
                .application(app5).principalAmount(bd("60000"))
                .annualInterestRate(bd4("0.0688")).termMonths(24)
                .monthlyPayment(emi5)
                .outstandingPrincipal(bd("55000"))
                .startDate(LocalDate.now().minusMonths(1))
                .endDate(LocalDate.now().minusMonths(1).plusMonths(24))
                .nextPaymentDate(LocalDate.now().plusDays(15))
                .status(LoanAccount.AccountStatus.ACTIVE).build());
        list.add(acc5);

        return list;
    }

    private void initSchedules(List<LoanAccount> accounts) {
        for (LoanAccount account : accounts) {
            generateAmortizationSchedule(account);
        }
    }

    private void generateAmortizationSchedule(LoanAccount account) {
        BigDecimal principal = account.getPrincipalAmount();
        BigDecimal annualRate = account.getAnnualInterestRate();
        int termMonths = account.getTermMonths();
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
        BigDecimal emi = account.getMonthlyPayment();
        BigDecimal balance = principal;
        LocalDate dueDate = account.getStartDate().plusMonths(1);
        for (int i = 1; i <= termMonths; i++) {
            BigDecimal interest = balance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principalPart = emi.subtract(interest).setScale(2, RoundingMode.HALF_UP);
            if (i == termMonths) {
                // Last period: pay remaining balance
                principalPart = balance;
                interest = emi.subtract(principalPart);
                if (interest.compareTo(BigDecimal.ZERO) < 0) interest = BigDecimal.ZERO;
            }
            balance = balance.subtract(principalPart).setScale(2, RoundingMode.HALF_UP);
            if (balance.compareTo(BigDecimal.ZERO) < 0) balance = BigDecimal.ZERO;
            scheduleRepo.save(RepaymentSchedule.builder()
                    .account(account)
                    .periodNumber(i)
                    .totalDue(emi)
                    .principalDue(principalPart)
                    .interestDue(interest)
                    .balance(balance)
                    .dueDate(dueDate)
                    .status(RepaymentSchedule.ScheduleStatus.PENDING)
                    .build());
            dueDate = dueDate.plusMonths(1);
        }
    }

    private void initRepayments(List<LoanAccount> accounts) {
        // 2-3 repayments per account
        for (int i = 0; i < accounts.size(); i++) {
            LoanAccount acc = accounts.get(i);
            int numPayments = (i % 2 == 0) ? 3 : 2;
            for (int period = 1; period <= numPayments; period++) {
                BigDecimal emi = acc.getMonthlyPayment();
                BigDecimal monthlyRate = acc.getAnnualInterestRate()
                        .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
                BigDecimal interestPaid = acc.getPrincipalAmount().multiply(monthlyRate)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal principalPaid = emi.subtract(interestPaid).setScale(2, RoundingMode.HALF_UP);
                repaymentRepo.save(RepaymentRecord.builder()
                        .account(acc)
                        .amount(emi)
                        .principalPaid(principalPaid)
                        .interestPaid(interestPaid)
                        .paymentDate(LocalDate.now().minusMonths(numPayments - period + 1))
                        .periodNumber(period)
                        .status(period == numPayments && i == 3
                                ? RepaymentRecord.RepaymentStatus.LATE
                                : RepaymentRecord.RepaymentStatus.ON_TIME)
                        .paymentMethod("BANK_TRANSFER")
                        .build());
            }
        }
    }

    private BigDecimal calculateEMI(BigDecimal principal, BigDecimal annualRate, int termMonths) {
        double r = annualRate.doubleValue() / 12.0;
        double n = termMonths;
        double p = principal.doubleValue();
        if (r == 0) return BigDecimal.valueOf(p / n).setScale(2, RoundingMode.HALF_UP);
        double emi = p * r * Math.pow(1 + r, n) / (Math.pow(1 + r, n) - 1);
        return BigDecimal.valueOf(emi).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal bd(String val) { return new BigDecimal(val); }
    private BigDecimal bd4(String val) { return new BigDecimal(val).setScale(4, RoundingMode.HALF_UP); }
}
