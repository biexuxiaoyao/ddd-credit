package com.example.credit.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_customer")
public class CustomerPO {

    @Id
    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(length = 64)
    private String name;

    @Column(name = "id_card", length = 18, unique = true)
    private String idCard;

    @Column(length = 16)
    private String phone;
}
