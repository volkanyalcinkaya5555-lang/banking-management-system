package com.aldervale.banking.config;

import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.AccountType;
import com.aldervale.banking.entity.Category;
import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.Transaction;
import com.aldervale.banking.entity.TransactionType;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.repository.AccountRepository;
import com.aldervale.banking.repository.TransactionRepository;
import com.aldervale.banking.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills an empty database with fictional customers and six months of activity. The random seed is
 * fixed and dates are relative to today, so the charts always look alive.
 */
@Component
@ConditionalOnBooleanProperty("app.demo-data.enabled")
public class DemoDataLoader implements ApplicationRunner {

    private static final int MONTHS_OF_HISTORY = 6;

    private final UserRepository users;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final Random random = new Random(42);

    /** A planned balance change. Entries are applied in date order to keep every balance correct. */
    private record Entry(LocalDateTime time, Runnable action) {
    }

    /** A place where demo customers spend money, with the usual price range in dollars. */
    private record Merchant(String name, Category category, int from, int to) {
    }

    private static final List<Merchant> MERCHANTS = List.of(
            new Merchant("Greenleaf Market", Category.GROCERIES, 35, 120),
            new Merchant("Corner Grocery", Category.GROCERIES, 12, 45),
            new Merchant("City Transit Pass", Category.TRANSPORT, 20, 60),
            new Merchant("Fuel Station", Category.TRANSPORT, 35, 70),
            new Merchant("Olive & Thyme Bistro", Category.DINING, 25, 85),
            new Merchant("Morning Roast Coffee", Category.DINING, 5, 18),
            new Merchant("Harbor Home Goods", Category.SHOPPING, 30, 160),
            new Merchant("Cinema Tickets", Category.ENTERTAINMENT, 14, 40),
            new Merchant("Wellness Pharmacy", Category.HEALTH, 12, 65));

    public DemoDataLoader(UserRepository users, AccountRepository accounts, TransactionRepository transactions,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.accounts = accounts;
        this.transactions = transactions;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        YearMonth firstMonth = YearMonth.from(now).minusMonths(MONTHS_OF_HISTORY - 1L);
        // Opened a month earlier, so the opening deposits do not dominate the six-month charts.
        LocalDateTime opened = firstMonth.minusMonths(1).atDay(20).atTime(9, 0);

        createUser("Alex Morgan", "admin@aldervale.example", "Admin123!", Role.ADMIN, opened.minusDays(3));
        User emma = createUser("Emma Carter", "emma@aldervale.example", "Demo123!", Role.CUSTOMER, opened);
        User liam = createUser("Liam Brooks", "liam@aldervale.example", "Demo123!", Role.CUSTOMER,
                opened.plusHours(1));

        Account emmaChecking = createAccount("1048273956", emma, AccountType.CHECKING, opened);
        Account emmaSavings = createAccount("1048273964", emma, AccountType.SAVINGS, opened.plusMinutes(5));
        Account liamChecking = createAccount("2093847561", liam, AccountType.CHECKING, opened.plusHours(1));

        List<Entry> entries = new ArrayList<>();
        entries.add(deposit(emmaChecking, "2400.00", Category.OTHER_INCOME, "Opening deposit", opened.plusHours(1)));
        entries.add(deposit(emmaSavings, "5200.00", Category.OTHER_INCOME, "Opening deposit", opened.plusHours(1)));
        entries.add(deposit(liamChecking, "1800.00", Category.OTHER_INCOME, "Opening deposit", opened.plusHours(2)));

        for (int i = 0; i < MONTHS_OF_HISTORY; i++) {
            YearMonth month = firstMonth.plusMonths(i);
            planMonth(entries, month, emmaChecking, "4250.00", "1350.00", 24);
            planMonth(entries, month, liamChecking, "3600.00", "1100.00", 18);
            if (i % 2 == 1) {
                entries.add(deposit(emmaChecking, amount(250, 900).toPlainString(), Category.OTHER_INCOME,
                        "Freelance project", month.atDay(12).atTime(15, 30)));
            }
            entries.add(transfer(emmaChecking, emmaSavings, "500.00", Category.OWN_TRANSFER,
                    Category.OWN_TRANSFER, "Monthly savings", month.atDay(2).atTime(10, 15)));
            entries.add(transfer(liamChecking, emmaChecking, "64.50", Category.UTILITIES,
                    Category.TRANSFER_RECEIVED, "Shared internet bill", month.atDay(8).atTime(18, 40)));
            entries.add(transfer(emmaChecking, liamChecking, amount(30, 90).toPlainString(), Category.DINING,
                    Category.TRANSFER_RECEIVED, "Dinner split", month.atDay(17).atTime(21, 5)));
        }

        entries.stream()
                .filter(entry -> entry.time().isBefore(now))
                .sorted(Comparator.comparing(Entry::time))
                .forEach(entry -> entry.action().run());
    }

    private void planMonth(List<Entry> entries, YearMonth month, Account account, String salary, String rent,
                           int purchases) {
        entries.add(deposit(account, salary, Category.SALARY, "Monthly salary", month.atDay(1).atTime(12, 0)));
        entries.add(withdraw(account, new BigDecimal(rent), Category.HOUSING, "Apartment rent",
                month.atDay(3).atTime(9, 30)));
        entries.add(withdraw(account, amount(90, 150), Category.UTILITIES, "Electricity and water",
                month.atDay(6).atTime(11, 20)));
        for (int i = 0; i < purchases; i++) {
            Merchant merchant = MERCHANTS.get(random.nextInt(MERCHANTS.size()));
            LocalDateTime time = month.atDay(2 + random.nextInt(month.lengthOfMonth() - 1))
                    .atTime(8 + random.nextInt(13), random.nextInt(60));
            entries.add(withdraw(account, amount(merchant.from(), merchant.to()), merchant.category(),
                    merchant.name(), time));
        }
    }

    private Entry deposit(Account account, String amount, Category category, String description,
                          LocalDateTime time) {
        BigDecimal value = new BigDecimal(amount);
        return new Entry(time, () -> {
            account.deposit(value);
            transactions.save(Transaction.cash(account, TransactionType.DEPOSIT, category, value, description, time));
        });
    }

    private Entry withdraw(Account account, BigDecimal value, Category category, String description,
                           LocalDateTime time) {
        return new Entry(time, () -> {
            account.withdraw(value);
            transactions.save(
                    Transaction.cash(account, TransactionType.WITHDRAWAL, category, value, description, time));
        });
    }

    private Entry transfer(Account from, Account to, String amount, Category sentAs, Category receivedAs,
                           String description, LocalDateTime time) {
        BigDecimal value = new BigDecimal(amount);
        return new Entry(time, () -> {
            from.withdraw(value);
            to.deposit(value);
            String reference = Transaction.newReference();
            transactions.save(Transaction.transfer(reference, from, TransactionType.TRANSFER_OUT, sentAs, value,
                    description, to, time));
            transactions.save(Transaction.transfer(reference, to, TransactionType.TRANSFER_IN, receivedAs, value,
                    description, from, time));
        });
    }

    /** Random price between two whole dollar amounts, including cents. */
    private BigDecimal amount(int from, int to) {
        return BigDecimal.valueOf(random.nextInt(from * 100, to * 100), 2);
    }

    private User createUser(String name, String email, String password, Role role, LocalDateTime createdAt) {
        return users.save(new User(name, email, passwordEncoder.encode(password), role, createdAt));
    }

    private Account createAccount(String number, User owner, AccountType type, LocalDateTime createdAt) {
        return accounts.save(new Account(number, owner, type, createdAt));
    }
}
