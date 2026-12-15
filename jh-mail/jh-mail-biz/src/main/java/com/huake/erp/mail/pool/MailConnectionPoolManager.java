package com.huake.erp.mail.pool;

import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.vo.receive.MailAuthInfo;

import javax.mail.MessagingException;
import java.util.Map;
import java.util.function.Function;

/**
 * 邮件连接池管理器接口
 * 提供邮件Store连接的池化管理功能
 *
 * @author 杨海生
 * @since 2025-8-19
 */
public interface MailConnectionPoolManager {

    /**
     * 从连接池获取Store连接
     *
     * @param mailAuthInfo 邮箱认证信息
     * @return Store连接包装器
     * @throws MessagingException 连接异常
     */
    MailStoreWrapper borrowConnection(MailAuthInfo mailAuthInfo) throws MessagingException;

    /**
     * 从连接池获取Store连接（仅使用账户ID）
     *
     * @param accountId 账户ID
     * @return Store连接包装器
     * @throws MessagingException 连接异常
     */
    MailStoreWrapper borrowConnection(long accountId) throws MessagingException;

    /**
     * 归还Store连接到连接池
     *
     * @param storeWrapper Store连接包装器
     * @param mailAuthInfo 邮箱认证信息
     */
    void returnConnection(MailStoreWrapper storeWrapper, MailAuthInfo mailAuthInfo);

    /**
     * 归还Store连接到连接池
     *
     * @param mailFolder 邮件文件夹
     * @param accountId  账户id
     */
    void returnConnection(MailFolder mailFolder, Long accountId);


    /**
     * 归还Store连接到连接池（仅使用账户ID）
     *
     * @param storeWrapper Store连接包装器
     * @param accountId    账户ID
     */
    void returnConnection(MailStoreWrapper storeWrapper, long accountId);

    /**
     * 验证连接是否有效
     *
     * @param storeWrapper Store连接包装器
     * @return 连接是否有效
     */
    boolean validateConnection(MailStoreWrapper storeWrapper);

    /**
     * 销毁连接
     *
     * @param storeWrapper Store连接包装器
     */
    void destroyConnection(MailStoreWrapper storeWrapper);


    /**
     * 关闭连接池
     */
    void shutdown();

    /**
     * 清理指定账户的连接池
     *
     * @param accountId 账户标识
     */
    void clearPool(Long accountId);

    /**
     * 使连接失效并从连接池中移除
     *
     * @param accountKey   账户标识
     * @param storeWrapper Store连接包装器
     */
    void invalidateConnection(String accountKey, MailStoreWrapper storeWrapper);

    /**
     * 通过账户ID和文件夹全名获取MailFolder
     *
     * @param accountId      账户ID
     * @param folderFullName 文件夹全名
     * @return MailFolder实例
     * @throws MessagingException 连接异常
     */
    MailFolder getMailFolder(long accountId, String folderFullName) throws MessagingException;

    /**
     * 执行需要MailFolder的操作，自动管理连接生命周期
     *
     * @param accountId      账户ID
     * @param folderFullName 文件夹全名
     * @param operation      需要执行的操作，接收MailFolder参数并返回结果
     * @param <T>            操作返回值类型
     * @return 操作执行结果。未借到连接时返回null，且不执行操作
     * @throws MessagingException 连接异常
     */
    <T> T executeWithMailFolder(long accountId, String folderFullName,
                                Function<MailFolder, T> operation) throws MessagingException;

    /**
     * 设置连接池配置
     *
     * @param poolConfig 连接池配置
     */
    void setPoolConfig(com.huake.erp.mail.config.MailPoolConfig poolConfig);

    /**
     * 获取当前连接池统计快照
     */
    Map<Long, MailPoolStats> getStats();
}
