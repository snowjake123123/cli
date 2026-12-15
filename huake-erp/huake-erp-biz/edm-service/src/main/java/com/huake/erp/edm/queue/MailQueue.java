package com.huake.erp.edm.queue;


import com.huake.erp.edm.entity.EdmEmail;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * 邮件队列
 */
public final class MailQueue {
    //队列大小
    static final int QUEUE_MAX_SIZE = 1000;

    static BlockingQueue<EdmEmail> blockingQueue = new LinkedBlockingQueue<>(QUEUE_MAX_SIZE);

    /**
     * 私有的默认构造子，保证外界无法直接实例化
     */
    private MailQueue() {
    }

    //单例队列
    public static MailQueue getMailQueue() {
        return SingletonHolder.MAIL_QUEUE;
    }

    //生产入队
    public void produce(EdmEmail mail) throws InterruptedException {
        blockingQueue.put(mail);
    }

    //消费出队
    public EdmEmail consume() throws InterruptedException {
        return blockingQueue.take();
    }

    // 获取队列大小
    public int size() {
        return blockingQueue.size();
    }

    /**
     * 类级的内部类，也就是静态的成员式内部类，该内部类的实例与外部类的实例
     * 没有绑定关系，而且只有被调用到才会装载，从而实现了延迟加载
     */
    private final class SingletonHolder {
        /**
         * 静态初始化器，由JVM来保证线程安全
         */
        private static final MailQueue MAIL_QUEUE = new MailQueue();
    }
}
