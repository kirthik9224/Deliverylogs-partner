package com.deliverylog.service;

import com.deliverylog.dto.ComplaintDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Order;
import com.deliverylog.entity.OrderReview;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.OrderRepository;
import com.deliverylog.repository.OrderReviewRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final OrderReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final DeliveryLogMapper mapper;

    public ReviewService(
            OrderReviewRepository reviewRepository,
            OrderRepository orderRepository,
            DeliveryPartnerRepository partnerRepository,
            DeliveryLogMapper mapper) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.partnerRepository = partnerRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public ComplaintDtos.ReviewsSummaryResponse getReviews(Long partnerId) {
        List<OrderReview> list = reviewRepository.findByPartnerIdOrderByReviewedAtDesc(partnerId);
        double avg = list.isEmpty()
                ? 5.0
                : list.stream().mapToInt(OrderReview::getRating).average().orElse(5.0);
        double roundedAvg = BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP).doubleValue();
        List<ComplaintDtos.OrderReviewResponse> items = list.stream()
                .map(mapper::toOrderReviewResponse)
                .toList();
        return new ComplaintDtos.ReviewsSummaryResponse(roundedAvg, items.size(), items);
    }

    @Transactional
    public ComplaintDtos.OrderReviewResponse submitReview(
            DeliveryPartner partner, Long orderId, ComplaintDtos.CreateReviewRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (order.getAssignedPartner() == null || !order.getAssignedPartner().getId().equals(partner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Order does not belong to this partner");
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Customer reviews can only be added for DELIVERED orders");
        }

        OrderReview review = reviewRepository.findByOrderId(orderId).orElseGet(OrderReview::new);
        review.setOrder(order);
        review.setPartner(partner);
        review.setPlatform(order.getPlatform());
        review.setCustomerName(request.customerName() != null && !request.customerName().isBlank()
                ? request.customerName().trim() : order.getCustomerName());
        review.setRating(request.rating());
        review.setComment(request.comment().trim());
        review.setReviewedAt(LocalDateTime.now());
        review = reviewRepository.save(review);

        List<OrderReview> all = reviewRepository.findByPartnerIdOrderByReviewedAtDesc(partner.getId());
        double avg = all.stream().mapToInt(OrderReview::getRating).average().orElse(4.85);
        partner.setRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        partnerRepository.save(partner);

        return mapper.toOrderReviewResponse(review);
    }
}
