package me.tuhin47.orderservice.model;

import jakarta.persistence.*;
import lombok.*;
import me.tuhin47.config.redis.RedisUserService;
import me.tuhin47.config.security.AuthenticatedUser;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.entity.audit.UserDateAudit;
import me.tuhin47.entity.security.IOwner;
import me.tuhin47.utils.RoleUtils;

import java.io.Serial;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "order_details")
@Getter
@Setter
@ToString
@RequiredArgsConstructor
@AllArgsConstructor
@Builder
public class Order extends UserDateAudit<String> implements IOwner {

    @Serial
    private static final long serialVersionUID = -629300147502691040L;

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "product_id")
    private String productId;

    @Column(name = "quantity")
    private long quantity;

    @Column(name = "order_date")
    private Instant orderDate;

    @Column(name = "status", length = 50)
    private String orderStatus;

    @Column(name = "total_amount")
    private double amount;

    @Column(name = "user_id", length = 100)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", length = 30)
    private PaymentMode paymentMode;

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> items = new ArrayList<>();

    @Override
    public boolean isOwner() {
        AuthenticatedUser currentUser = RedisUserService.getCurrentUser();
        if (currentUser == null) {
            return false;
        }
        String ownerId = userId == null ? getCreatedBy() : userId;
        return (ownerId != null && Objects.equals(currentUser.getUserId(), ownerId))
            || currentUser.getAuthorityNames().contains(RoleUtils.ROLE_ADMIN);
    }

}
