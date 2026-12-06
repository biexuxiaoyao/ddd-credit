package com.example.credit.domain.shared;

/** 聚合/资源不存在异常。 */
public class ResourceNotFoundException extends DomainException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
