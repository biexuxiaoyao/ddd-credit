package com.example.credit.domain.customer;

import com.example.credit.domain.shared.DomainException;

/**
 * 客户（简单实体 + 事务脚本）——【建模决策表】示范：
 * 客户资料是典型的"数据密集、规则稀疏"，不需要聚合；
 * 真正的信贷规则都在申请/额度/借据上。身份证号承担业务唯一性（DB 唯一索引兜底）。
 */
public class Customer {

    private String customerId;
    private String name;
    private String idCard;
    private String phone;

    public Customer(String customerId, String name, String idCard, String phone) {
        if (idCard == null || !idCard.matches("\\d{17}[\\dXx]")) {
            throw new DomainException("身份证号格式非法: " + idCard);
        }
        this.customerId = customerId;
        this.name = name;
        this.idCard = idCard;
        this.phone = phone;
    }

    public String getCustomerId() { return customerId; }
    public String getName() { return name; }
    public String getIdCard() { return idCard; }
    public String getPhone() { return phone; }
}
