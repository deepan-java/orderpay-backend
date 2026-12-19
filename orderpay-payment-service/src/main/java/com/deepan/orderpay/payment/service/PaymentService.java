    package com.deepan.orderpay.payment.service;

    import com.deepan.orderpay.payment.dto.PaymentStatusCountResponse;
    import com.deepan.orderpay.payment.entity.Payment;
    import com.deepan.orderpay.payment.dto.PaymentRequest;
    import com.deepan.orderpay.payment.dto.PaymentResponse;
    import com.deepan.orderpay.payment.repository.PaymentJdbcRepository;
    import org.springframework.http.HttpStatus;
    import com.deepan.orderpay.payment.entity.PaymentMethod;
    import com.deepan.orderpay.payment.entity.PaymentStatus;
    import org.springframework.dao.DataIntegrityViolationException;
    import org.springframework.web.server.ResponseStatusException;
    import com.deepan.orderpay.payment.repository.PaymentRepository;
    import org.springframework.stereotype.Service;

    import java.math.BigDecimal;
    import java.util.List;

    @Service
    public class PaymentService {

        private final PaymentRepository paymentRepository;
        private final PaymentJdbcRepository paymentJdbcRepository;

        public PaymentService(
                PaymentRepository paymentRepository,
                PaymentJdbcRepository paymentJdbcRepository) {
            this.paymentRepository = paymentRepository;
            this.paymentJdbcRepository = paymentJdbcRepository;
        }

        public List<PaymentResponse> getPaymentHistory(Long orderId,int size,int offset) {
            return paymentJdbcRepository.findPaymentsByOrderId(orderId, size, offset);
        }

        public PaymentResponse processPayment(
                PaymentRequest request,
                String idempotencyKey) {

            // Step 1: Check whether this key was already used
            Payment existingPayment =
                    checkExistingPayment(idempotencyKey, request);

            if (existingPayment != null) {
                return convertToResponse(existingPayment);
            }

            // Step 2: Create a new payment
            Payment payment = new Payment();

            payment.setOrderId(request.getOrderId());
            payment.setAmount(request.getAmount());
            payment.setPaymentMethod(request.getPaymentMethod());
            payment.setIdempotencyKey(idempotencyKey);

            // Step 3: Simulate payment processing
            if (request.getPaymentMethod() == PaymentMethod.NET_BANKING) {
                payment.setStatus(PaymentStatus.FAILED);
            } else {
                payment.setStatus(PaymentStatus.SUCCESS);
            }

            try {
                Payment savedPayment = paymentRepository.saveAndFlush(payment);
                return convertToResponse(savedPayment);
            } catch (DataIntegrityViolationException exception) {

                Payment concurrentPayment = paymentRepository
                        .findByIdempotencyKey(idempotencyKey)
                        .orElse(null);

                if (concurrentPayment == null) {
                    throw exception;
                }
                boolean sameRequest =
                        concurrentPayment.getOrderId().equals(request.getOrderId())
                                && concurrentPayment.getAmount().compareTo(request.getAmount()) == 0
                                && concurrentPayment.getPaymentMethod() == request.getPaymentMethod();

                if (!sameRequest) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Idempotency key already used with different payment details"
                    );
                }
                return convertToResponse(concurrentPayment);
            }
        }

        private Payment checkExistingPayment(
                String idempotencyKey,
                PaymentRequest request) {
            return paymentRepository
                    .findByIdempotencyKey(idempotencyKey)
                    .map(existingPayment -> {
                        boolean sameRequest =
                                existingPayment.getOrderId().equals(request.getOrderId())
                                        && existingPayment.getAmount().compareTo(request.getAmount()) == 0
                                        && existingPayment.getPaymentMethod() == request.getPaymentMethod();
                        if (!sameRequest) {
                            throw new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "Idempotency key already used with different payment details"
                            );
                        }
                        return existingPayment;
                    })
                    .orElse(null);
        }

        public BigDecimal getTotalSuccessfulPaymentAmount() {
            return paymentJdbcRepository.getTotalSuccessfulPaymentAmount();
        }

        public PaymentStatusCountResponse getPaymentStatusCounts() {
            return paymentJdbcRepository.getPaymentStatusCounts();
        }


        private PaymentResponse convertToResponse(Payment payment) {
            PaymentResponse response = new PaymentResponse();
            response.setPaymentId(payment.getId());
            response.setOrderId(payment.getOrderId());
            response.setAmount(payment.getAmount());
            response.setPaymentMethod(payment.getPaymentMethod());
            response.setStatus(payment.getStatus());
            response.setCreatedAt(payment.getCreatedAt());
            return response;
        }


    }
