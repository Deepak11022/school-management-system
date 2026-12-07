package com.school.management;

import com.school.management.dto.PaymentRequest;
import com.school.management.entity.FeeAssignment;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.FeeFrequency;
import com.school.management.entity.FeeStructure;
import com.school.management.entity.FeeType;
import com.school.management.entity.PaymentMethod;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.repository.FeeAssignmentRepository;
import com.school.management.repository.FeeStructureRepository;
import com.school.management.repository.PaymentRepository;
import com.school.management.repository.PaymentReceiptRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.service.PaymentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Concurrent payment protection. Two concurrent full payments for the same
 * outstanding balance: pessimistic @Lock + re-read inside tx + re-compute +
 * unique idempotency + rollback => exactly ONE succeeds, NO overpayment.
 * NOT @Transactional at class; cleans up.
 */
@SpringBootTest
class FeeConcurrencyTest {

    @Autowired private PaymentService paymentService;
    @Autowired private FeeAssignmentRepository feeAssignmentRepository;
    @Autowired private FeeStructureRepository feeStructureRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PaymentReceiptRepository paymentReceiptRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private SchoolClassRepository schoolClassRepository;

    private String testRun = "conc-" + java.util.UUID.randomUUID().toString().replace("-", "");
    private SchoolClass cls; private Section sec; private Student stu; private FeeStructure fs; private FeeAssignment fa;
    private FeeAssignment fa2; private FeeStructure fs2;

    @org.junit.jupiter.api.BeforeEach
    void preCleanup() { cleanup(); purgeStaleFixtures(); }

    @AfterEach
    void cleanup() {
        // FK-safe order: delete DEPENDENT payments first, then fee assignment, then structure/student/section/class.
        if (fa2 != null && fa2.getId() != null) {
            paymentRepository.findByFeeAssignment_IdOrderByCreatedAtAsc(fa2.getId()).forEach(p -> {
                paymentReceiptRepository.findByPayment_Id(p.getId()).ifPresent(paymentReceiptRepository::delete);
                paymentRepository.delete(p);
            });
            feeAssignmentRepository.findById(fa2.getId()).ifPresent(feeAssignmentRepository::delete);
        }
        if (fs2 != null && fs2.getId() != null) { feeStructureRepository.findById(fs2.getId()).ifPresent(feeStructureRepository::delete); }
        if (fa != null && fa.getId() != null) {
            // remove payments referencing this assignment (and any payment for this assignment) before deleting it
            paymentRepository.findByFeeAssignment_IdOrderByCreatedAtAsc(fa.getId())
                    .forEach(p -> {
                        // payment_receipts -> payments -> fee_assignments (FK-safe)
                        paymentReceiptRepository.findByPayment_Id(p.getId()).ifPresent(paymentReceiptRepository::delete);
                        paymentRepository.delete(p);
                    });
            paymentRepository.flush();
            // also remove any orphan test payments by this run's keys for this assignment
            feeAssignmentRepository.findById(fa.getId()).ifPresent(feeAssignmentRepository::delete);
        }
        if (fs != null && fs.getId() != null) { feeStructureRepository.findById(fs.getId()).ifPresent(feeStructureRepository::delete); }
        if (stu != null && stu.getId() != null) { studentRepository.findById(stu.getId()).ifPresent(studentRepository::delete); }
        if (sec != null && sec.getId() != null) { sectionRepository.findById(sec.getId()).ifPresent(sectionRepository::delete); }
        if (cls != null && cls.getId() != null) { schoolClassRepository.findById(cls.getId()).ifPresent(schoolClassRepository::delete); }
    }

    @Test
    void concurrentPaymentsCannotOverpay() throws Exception {
        // setup (unique class name avoids clashing with seeded data / other runs)
        cls = schoolClassRepository.save(new SchoolClass("CONC-FEE-CLS-" + System.nanoTime()));
        sec = new Section(); sec.setSectionName("A"); sec.setSchoolClass(cls); sec = sectionRepository.save(sec);
        stu = new Student(); stu.setAdmissionNumber("CONC-FEE-1-" + System.nanoTime()); stu.setFirstName("C"); stu.setSection(sec); stu = studentRepository.save(stu);
        fs = new FeeStructure(); fs.setName("T"); fs.setFeeType(FeeType.TUITION); fs.setAmountMinorUnits(100000L);
        fs.setCurrency("INR"); fs.setFrequency(FeeFrequency.ONE_TIME); fs = feeStructureRepository.save(fs);
        fa = new FeeAssignment(); fa.setStudent(stu); fa.setFeeStructure(fs); fa.setPeriod("ONE_TIME");
        fa.setAssignedAmountMinorUnits(100000L); fa.setCurrency("INR"); fa.setDueDate(LocalDate.now());
        fa.setStatus(FeeAssignmentStatus.PENDING); fa = feeAssignmentRepository.saveAndFlush(fa);

        int threads = 2;
        ExecutorService exec = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            final int n = i;
            exec.submit(() -> {
                try {
                    ready.countDown(); start.await();
                    PaymentRequest req = new PaymentRequest(fa.getId(), 100000L, LocalDate.now(), PaymentMethod.CASH,
                            null, testRun + "-conc-key-" + n, null);
                    paymentService.recordPayment(req, null);
                    success.incrementAndGet();
                } catch (Exception e) {
                    if (e instanceof org.springframework.web.server.ResponseStatusException
                            || e instanceof com.school.management.exception.DuplicateResourceException
                            || e instanceof org.springframework.orm.ObjectOptimisticLockingFailureException
                            || e instanceof org.springframework.dao.DataIntegrityViolationException
                            || e instanceof jakarta.persistence.OptimisticLockException) {
                        conflict.incrementAndGet();
                    } else {
                        other.incrementAndGet();
                    }
                }
            });
        }
        ready.await();
        start.countDown();
        exec.shutdown();
        exec.awaitTermination(30, TimeUnit.SECONDS);

        // exactly one winner; total collected == assigned; no overpayment; rollback preserved
        System.out.println("CONCURRENCY success=" + success.get() + " conflict=" + conflict.get() + " other=" + other.get());
        assertEquals(1, success.get(), "exactly one concurrent payment should succeed");
        assertEquals(1, conflict.get(), "the other should be rejected as conflict/overpayment/duplicate");
        assertEquals(0, other.get(), "no unexpected errors");
        long collected = paymentRepository.findHistoryByAssignment(fa.getId()).stream()
                .mapToLong(p -> com.school.management.service.FeeCalculation.signedContribution(p)).sum();
        assertEquals(100000L, collected, "no overpayment; total collected == assigned");
    }

    /** Regression: concurrent requests with the SAME idempotency key -> one success, one conflict. */
    @Test
    void concurrentSameIdempotencyKey() throws Exception {
        setupFixture();
        String key = testRun + "-shared-key";
        AtomicInteger success = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        ExecutorService exec = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < 2; i++) {
            exec.submit(() -> {
                try {
                    ready.countDown(); start.await();
                    paymentService.recordPayment(new PaymentRequest(fa.getId(), 100000L, LocalDate.now(),
                            PaymentMethod.CASH, null, key, null), null);
                    success.incrementAndGet();
                } catch (Exception e) {
                    if (e instanceof org.springframework.web.server.ResponseStatusException
                            || e instanceof com.school.management.exception.DuplicateResourceException
                            || e instanceof org.springframework.dao.DataIntegrityViolationException
                            || e instanceof org.springframework.orm.ObjectOptimisticLockingFailureException
                            || e instanceof jakarta.persistence.OptimisticLockException) conflict.incrementAndGet();
                    else other.incrementAndGet();
                }
            });
        }
        ready.await(); start.countDown(); exec.shutdown(); exec.awaitTermination(30, TimeUnit.SECONDS);
        assertEquals(1, success.get());
        assertEquals(1, conflict.get());
        assertEquals(0, other.get());
    }

    /** Regression: duplicate idempotency keys across DIFFERENT fee assignments -> second is rejected 409. */
    @Test
    void duplicateIdempotencyKeyAcrossAssignments() throws Exception {
        setupFixture();
        setupSecondAssignment();
        String key = testRun + "-cross-key";
        paymentService.recordPayment(new PaymentRequest(fa.getId(), 100000L, LocalDate.now(),
                PaymentMethod.CASH, null, key, null), null);
        org.junit.jupiter.api.Assertions.assertThrows(
                com.school.management.exception.DuplicateResourceException.class,
                () -> paymentService.recordPayment(new PaymentRequest(fa2.getId(), 100000L, LocalDate.now(),
                        PaymentMethod.CASH, null, key, null), null));
        long count = paymentRepository.findAll().stream()
                .filter(p -> key.equals(p.getIdempotencyKey())).count();
        assertEquals(1L, count, "exactly one payment recorded for the shared idempotency key");
    }
    private void setupFixture() {
        if (fa != null) return;
        cls = schoolClassRepository.save(new SchoolClass("CONC-FEE-CLS-" + System.nanoTime()));
        sec = new Section(); sec.setSectionName("A"); sec.setSchoolClass(cls); sec = sectionRepository.save(sec);
        stu = new Student(); stu.setAdmissionNumber("CONC-FEE-1-" + System.nanoTime()); stu.setFirstName("C"); stu.setSection(sec); stu = studentRepository.save(stu);
        fs = new FeeStructure(); fs.setName("T"); fs.setFeeType(FeeType.TUITION); fs.setAmountMinorUnits(100000L);
        fs.setCurrency("INR"); fs.setFrequency(FeeFrequency.ONE_TIME); fs = feeStructureRepository.save(fs);
        fa = new FeeAssignment(); fa.setStudent(stu); fa.setFeeStructure(fs); fa.setPeriod("ONE_TIME");
        fa.setAssignedAmountMinorUnits(100000L); fa.setCurrency("INR"); fa.setDueDate(LocalDate.now());
        fa.setStatus(FeeAssignmentStatus.PENDING); fa = feeAssignmentRepository.saveAndFlush(fa);
    }

    private void setupSecondAssignment() {
        if (fa2 != null) return;
        fs2 = new FeeStructure(); fs2.setName("T2"); fs2.setFeeType(FeeType.TUITION); fs2.setAmountMinorUnits(100000L);
        fs2.setCurrency("INR"); fs2.setFrequency(FeeFrequency.ONE_TIME); fs2 = feeStructureRepository.save(fs2);
        fa2 = new FeeAssignment(); fa2.setStudent(stu); fa2.setFeeStructure(fs2); fa2.setPeriod("ONE_TIME");
        fa2.setAssignedAmountMinorUnits(100000L); fa2.setCurrency("INR"); fa2.setDueDate(LocalDate.now());
        fa2.setStatus(FeeAssignmentStatus.PENDING); fa2 = feeAssignmentRepository.saveAndFlush(fa2);
    }

    /** Remove rows left by earlier runs of THIS test class only (own fixture prefixes). */
    private void purgeStaleFixtures() {
        java.util.Set<Long> staleStudentIds = studentRepository.findAll().stream()
                .filter(s -> s.getAdmissionNumber() != null && s.getAdmissionNumber().startsWith("CONC-FEE-1"))
                .map(Student::getId).collect(java.util.stream.Collectors.toSet());
        java.util.Set<Long> staleClassIds = schoolClassRepository.findAll().stream()
                .filter(cl -> cl.getClassName() != null && cl.getClassName().startsWith("CONC-FEE-CLS"))
                .map(SchoolClass::getId).collect(java.util.stream.Collectors.toSet());

        for (FeeAssignment a : feeAssignmentRepository.findAll()) {
            Student s = a.getStudent(); // proxy: getId() does not initialize
            if (s != null && staleStudentIds.contains(s.getId())) {
                deletePaymentsAndReceipts(a);
                feeAssignmentRepository.delete(a);
            }
        }
        for (FeeStructure s : feeStructureRepository.findAll()) {
            if ("T".equals(s.getName()) || "T2".equals(s.getName())) feeStructureRepository.delete(s);
        }
        // students reference sections -> delete students first
        for (Long id : staleStudentIds) studentRepository.findById(id).ifPresent(studentRepository::delete);
        for (Section s : sectionRepository.findAll()) {
            SchoolClass cl = s.getSchoolClass();
            if ("A".equals(s.getSectionName()) && cl != null && staleClassIds.contains(cl.getId())) sectionRepository.delete(s);
        }
        for (Long id : staleClassIds) schoolClassRepository.findById(id).ifPresent(schoolClassRepository::delete);
    }
    private void deletePaymentsAndReceipts(FeeAssignment assignment) {
        paymentRepository.findByFeeAssignment_IdOrderByCreatedAtAsc(assignment.getId()).forEach(p -> {
            paymentReceiptRepository.findByPayment_Id(p.getId()).ifPresent(paymentReceiptRepository::delete);
            paymentRepository.delete(p);
        });
        paymentRepository.flush();
    }
}
