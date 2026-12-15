package com.huake.erp.edm.service;


import com.huake.erp.edm.entity.EdmEmail;

public interface EdmMailService {


    /**
     * 邮件发送
     */
    void send(EdmEmail mail) throws Exception;

    /**
     * 队列
     */
    void sendQueue(EdmEmail mail) throws Exception;

    /**
     * Redis 队列
     */
    void sendRedisQueue(EdmEmail mail) throws Exception;

}
