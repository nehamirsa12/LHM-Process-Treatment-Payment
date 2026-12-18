package lhm;

import lhm.model.*;
import lhm.payment.*;
import lhm.service.LHMSystem;
import org.junit.Test;
import static org.junit.Assert.*;

/** Task 3.2 - main success scenario and alternative / exception flows of UC-01. */
public class PaymentFlowTest extends TestBase {

    @Test public void selfPayByCardSucceeds_mainScenario() {
        final LHMSystem sys = newSystem();
        Payment p = sys.makePayment("T001", PayerType.SELF, PaymentMethod.CARD);
        assertTrue(p instanceof ClientPayment);
        assertEquals(PaymentStatus.PAID, p.getStatus());
        assertEquals(1390.00, p.getAmount(), DELTA);
        assertEquals(1, p.getAttempts());
        assertTrue(p.getInvoice().isPaid());
        assertTrue(sys.findTreatment("T001").isPaid());
        assertEquals("PAID", sys.getPaymentStatus(p.getPaymentId()));
        assertTrue(sys.issueReceipt(p.getPaymentId()).contains("1390.00"));
        assertEquals(1, notifier.getMessages().size());       // client notified once
    }
    @Test public void insuredPaymentSplitsInsuredAmountAndExcess_E1() {
        LHMSystem sys = newSystem();
        Payment p = sys.makePayment("T001", PayerType.INSURANCE, PaymentMethod.CARD);
        Invoice inv = p.getInvoice();
        assertEquals(139.00, inv.getSurcharge(), DELTA);                 // 10% of 1390
        assertEquals(1529.00, inv.getTotal(), DELTA);
        assertEquals(2, inv.getPayments().size());
        InsurancePayment ip = (InsurancePayment) inv.getPayments().get(0);
        ClientPayment cp = (ClientPayment) inv.getPayments().get(1);
        assertEquals(1000.00, ip.getInsuredAmount(), DELTA);             // capped by cover limit
        assertEquals(529.00, cp.getAmount(), DELTA);
        assertEquals(InsurerClaimProcessor.class, ip.getProcessor().getClass());
        assertEquals(CardProcessor.class, cp.getProcessor().getClass());
        assertTrue(inv.isPaid());
        assertEquals(1000.00, ip.getPolicy().getInsurer().getClaimsTotal(), DELTA);
    }
    @Test public void fullyCoveredTreatmentHasNoClientExcess_E1() {
        LHMSystem sys = newSystem();
        Payment p = sys.makePayment("T004", PayerType.INSURANCE, PaymentMethod.CARD);
        assertEquals(1, p.getInvoice().getPayments().size());            // 80 + 8 surcharge = 88 <= 1000
        assertEquals(88.00, p.getAmount(), DELTA);
        assertTrue(p.getInvoice().isPaid());
    }
    @Test public void expiredPolicyFallsBackToSelfPay_E2() {
        LHMSystem sys = newSystem();
        Payment p = sys.makePayment("T005", PayerType.INSURANCE, PaymentMethod.BANK_TRANSFER);   // client C002: expired policy only
        assertTrue(p instanceof ClientPayment);
        assertEquals(80.00, p.getAmount(), DELTA);
        assertEquals(0.0, p.getInvoice().getSurcharge(), DELTA);
        assertEquals(BankTransferProcessor.class, p.getProcessor().getClass());
    }
    @Test public void clientWithoutPolicyFallsBackToSelfPay_E2() {
        LHMSystem sys = newSystem();
        Payment p = sys.makePayment("T006", PayerType.INSURANCE, PaymentMethod.CARD);
        assertTrue(p instanceof ClientPayment);
    }
    @Test public void verifyInsuranceChecksDateAndInsurer() {
        LHMSystem sys = newSystem();
        assertTrue(sys.verifyInsurance("C001", "P-100"));
        assertFalse(sys.verifyInsurance("C001", "P-OLD"));     // expired
        assertFalse(sys.verifyInsurance("C002", "P-100"));     // not C002's policy
        assertFalse(sys.verifyInsurance("C001", "P-NONE"));
        assertFalse(sys.verifyInsurance("C999", "P-100"));
    }
    @Test public void approvedOnThirdAttempt_loopFragment() {
        LHMSystem sys = newSystem(new CardProcessor(2), new BankTransferProcessor());
        Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertEquals(PaymentStatus.PAID, p.getStatus());
        assertEquals(3, p.getAttempts());
    }
    @Test public void declinedThreeTimesFailsAndLeavesInvoiceOpen_E5() {
        LHMSystem sys = newSystem(new CardProcessor(3), new BankTransferProcessor());
        Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertEquals(PaymentStatus.FAILED, p.getStatus());
        assertEquals(Payment.MAX_AUTH_ATTEMPTS, p.getAttempts());
        assertFalse(p.getInvoice().isPaid());
        assertFalse(sys.findTreatment("T004").isPaid());
        assertTrue(notifier.getMessages().get(0).contains("FAILED"));
    }

    @Test public void retryWithAnotherChannelSucceeds_E5_bridgeSetProcessor() {
        LHMSystem sys = newSystem(new CardProcessor(3), new BankTransferProcessor());
        Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        p.setProcessor(new BankTransferProcessor());          // change channel through the Bridge
        assertTrue(sys.retryPayment(p.getPaymentId()));
        assertEquals(PaymentStatus.PAID, p.getStatus());
        assertEquals(BankTransferProcessor.class, p.getProcessor().getClass());
        assertTrue(p.getInvoice().isPaid());
    }
    @Test public void retryWithSameChannelCanSucceedAfterGatewayRecovers() {
        LHMSystem sys = newSystem(new CardProcessor(3), new BankTransferProcessor());   // 4th authorisation approves
        Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertTrue(sys.retryPayment(p.getPaymentId()));
    }
    @Test public void retryOfPaidPaymentIsRejected_BR10() {
        final LHMSystem sys = newSystem();
        final Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertViolation("BR-10", "pre", new Runnable() { public void run() { sys.retryPayment(p.getPaymentId()); } });
    }
    @Test public void failedInsuranceClaimFailsPaymentAndExcessWaits() {
        LHMSystem sys = newSystem();
        Insurer ins = data.insurer;
        ins.setAcceptingClaims(false);
        Payment p = sys.makePayment("T001", PayerType.INSURANCE, PaymentMethod.CARD);
        assertEquals(PaymentStatus.FAILED, p.getStatus());
        assertEquals(2, p.getInvoice().getPayments().size());
        assertEquals(PaymentStatus.PENDING, p.getInvoice().getPayments().get(1).getStatus());   // excess waits for the claim
        ins.setAcceptingClaims(true);
        assertTrue(sys.retryPayment(p.getPaymentId()));                 // insurer recovers; excess is paid now
        assertEquals(PaymentStatus.PAID, p.getInvoice().getPayments().get(1).getStatus());
        assertTrue(p.getInvoice().isPaid());
    }
    @Test public void cancelFailedPaymentLeavesInvoiceOpen_E6() {
        LHMSystem sys = newSystem(new CardProcessor(3), new BankTransferProcessor());
        Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertTrue(sys.cancelPayment(p.getPaymentId()));
        assertEquals("CANCELLED", sys.getPaymentStatus(p.getPaymentId()));
        assertFalse(p.getInvoice().isPaid());
    }
    @Test public void payAgainAfterCancelReusesInvoice() {
        LHMSystem sys = newSystem(new CardProcessor(3), new BankTransferProcessor());
        Payment p1 = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        sys.cancelPayment(p1.getPaymentId());
        Payment p2 = sys.makePayment("T004", PayerType.SELF, PaymentMethod.BANK_TRANSFER);
        assertSame(p1.getInvoice(), p2.getInvoice());
        assertEquals(PaymentStatus.PAID, p2.getStatus());
    }
}
