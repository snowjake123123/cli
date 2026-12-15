package com.huake.erp.asset.util;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import com.huake.erp.model.base.msg.AssetErrorCode;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 资产处置单收款链路的操作锁（生成其他收款单、收款单提交共用一把锁，按处置单id分键）。
 * <p>
 * 「同一张处置单同时只能存在一张未完成的其他收款单」这条约束光靠数据库读挡不住：可重复读的快照在事务第一次读时
 * 就建立了，别的事务刚提交的收款单这一轮读不到；而先放锁再提交也一样，锁放掉的瞬间上一笔还没落库，
 * 下一个请求拿得到锁却读不到它。所以锁必须在任何数据库读写之前拿到、在事务完成之后才放。
 * <p>
 * 一次操作涉及多张处置单时按id升序取锁，与各处置单头行的取锁顺序保持一致；只要有一把没拿到，
 * 就先把已经拿到的放掉再报错，不留没人释放的锁
 *
 * @author heyangyang
 * @since 2026-11-03
 */
public final class AssetDisposeReceiptLockUtil {

    private static final String LOCK_KEY = RedisKeyCacheUtil.PREFIX + "asset:dispose:receipt:%s";

    /**
     * 等锁时间不能只按"一笔提交几百毫秒"来定：持锁方拿到 Redis 锁之后还要去等处置单的头行锁，
     * 而审批回写只持有行锁、不持 Redis 锁，行锁最长要等 InnoDB 的锁等待超时。留 5 秒覆盖正常的
     * 提交耗时，等满还拿不到才认作冲突
     */
    private static final int WAIT_SECONDS = 5;

    private AssetDisposeReceiptLockUtil() {
    }

    /**
     * 锁住这批处置单的收款操作，并把释放挂到当前事务完成之后（当前无事务时立即释放）
     *
     * @param disposeOrderIds 处置单id集合
     */
    public static void lockAllAfterTransaction(Collection<Long> disposeOrderIds) {
        List<Long> ids = disposeOrderIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
        List<String> acquired = new ArrayList<>(ids.size());
        try {
            for (Long id : ids) {
                String key = lockKey(id);
                if (!RedissonUtil.tryLock(key, WAIT_SECONDS, TimeUnit.SECONDS)) {
                    // 这里报的是"抢不到锁"，不是"存在未完成收款单"：两者含义不同，混用会让用户以为已经有了单子，
                    // 实际只是有人正在同一张处置单上生成或提交（客户端断连时 tryLock 也返回 false，同样落在这个提示上）
                    throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_RECEIPT_BUSY);
                }
                acquired.add(key);
            }
        } catch (RuntimeException e) {
            acquired.forEach(RedissonUtil::unlock);
            throw e;
        }
        releaseAfterTransaction(acquired);
    }

    private static void releaseAfterTransaction(List<String> keys) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            keys.forEach(RedissonUtil::unlock);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                keys.forEach(RedissonUtil::unlock);
            }
        });
    }

    private static String lockKey(Long disposeOrderId) {
        return String.format(LOCK_KEY, disposeOrderId);
    }
}
