package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailSingleShowDispatchLane;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MailSingleShowDispatchLaneMapper extends BaseMapper<MailSingleShowDispatchLane> {
    /**
     * 创建发送通道或直接取得已有通道的排他锁，保留已有租约和节流时间。
     * https://docs.oracle.com/cd/E17952_01/mysql-8.0-en/innodb-locks-set.html
     */
    @Insert("INSERT INTO mail_single_show_dispatch_lane(sender_fingerprint,next_send_at,fence_version) " +
            "VALUES(#{fingerprint},NOW(),0) ON DUPLICATE KEY UPDATE fence_version=fence_version")
    int ensureLaneForClaim(@Param("fingerprint") String fingerprint);

    /**
     * 恢复过期明细前，按发送指纹锁定通道。
     */
    @Select("SELECT sender_fingerprint FROM mail_single_show_dispatch_lane WHERE sender_fingerprint=#{fingerprint} FOR UPDATE")
    String lockLane(@Param("fingerprint") String fingerprint);

    @Update("UPDATE mail_single_show_dispatch_lane SET lease_owner=#{owner},lease_token=#{token}," +
            "lease_until=DATE_ADD(NOW(),INTERVAL #{leaseSeconds} SECOND),fence_version=fence_version+1," +
            "current_detail_id=#{detailId} WHERE sender_fingerprint=#{fingerprint} " +
            "AND next_send_at<=NOW() AND (lease_until IS NULL OR lease_until<NOW())")
    int tryAcquire(@Param("fingerprint") String fingerprint, @Param("owner") String owner,
                   @Param("token") String token, @Param("detailId") Long detailId,
                   @Param("leaseSeconds") int leaseSeconds);

    @Select("SELECT * FROM mail_single_show_dispatch_lane WHERE sender_fingerprint=#{fingerprint}")
    MailSingleShowDispatchLane selectLane(@Param("fingerprint") String fingerprint);

    @Update("UPDATE mail_single_show_dispatch_lane SET lease_until=DATE_ADD(NOW(),INTERVAL #{leaseSeconds} SECOND) " +
            "WHERE sender_fingerprint=#{fingerprint} AND lease_token=#{token} AND fence_version=#{fence}")
    int renew(@Param("fingerprint") String fingerprint, @Param("token") String token,
              @Param("fence") Long fence, @Param("leaseSeconds") int leaseSeconds);

    @Update("UPDATE mail_single_show_dispatch_lane SET next_send_at=DATE_ADD(NOW(),INTERVAL #{delaySeconds} SECOND)," +
            "lease_owner=NULL,lease_token=NULL,lease_until=NULL,current_detail_id=NULL " +
            "WHERE sender_fingerprint=#{fingerprint} AND lease_token=#{token} AND fence_version=#{fence}")
    int releaseWithDelay(@Param("fingerprint") String fingerprint, @Param("token") String token,
                         @Param("fence") Long fence, @Param("delaySeconds") int delaySeconds);

    @Update("UPDATE mail_single_show_dispatch_lane SET lease_owner=NULL,lease_token=NULL,lease_until=NULL," +
            "current_detail_id=NULL WHERE sender_fingerprint=#{fingerprint} AND lease_token=#{token} " +
            "AND fence_version=#{fence}")
    int releaseNow(@Param("fingerprint") String fingerprint, @Param("token") String token,
                   @Param("fence") Long fence);

    @Update("UPDATE mail_single_show_dispatch_lane SET next_send_at=DATE_ADD(NOW(),INTERVAL #{delaySeconds} SECOND)," +
            "lease_owner=NULL,lease_token=NULL,lease_until=NULL,current_detail_id=NULL " +
            "WHERE sender_fingerprint=#{fingerprint} AND current_detail_id=#{detailId} " +
            "AND (lease_until IS NULL OR lease_until<NOW())")
    int releaseExpiredWithDelay(@Param("fingerprint") String fingerprint, @Param("detailId") Long detailId,
                                @Param("delaySeconds") int delaySeconds);
}
