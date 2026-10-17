package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.dto.payment.PaymentResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "bookingId", source = "booking.id")
    PaymentResponse toPaymentResponse(Payment payment);
}
