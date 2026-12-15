package com.huake.erp.flashnote.service.voice;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 「这个人是谁」的统一判定：选了系统用户就是内部员工（姓名取账号姓名，以后声纹归到这个账号），只填姓名就是外部人员。
 * 给说话人改名、在声纹库登记声纹都走这里，两处规则一致。
 *
 * @author kian
 * @since 2026-11-20
 */
@Component
public class PersonResolver {

    /** 内部员工：有系统账号 */
    public static final String INTERNAL = "INTERNAL";
    /** 外部人员：只有姓名 */
    public static final String EXTERNAL = "EXTERNAL";
    private static final int NAME_MAX = 50;

    @Resource
    private SysUserService sysUserService;

    /**
     * 一个人：系统用户（userId 有值）或外部人员。
     *
     * @param userId 系统用户 id，外部人员为空
     * @param name   显示的姓名
     * @param type   INTERNAL / EXTERNAL
     */
    @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
    public record Person(Long userId, String name, String type) {
    }

    /**
     * 按「选了用户还是填了姓名」得出这个人。
     *
     * @param orgId  所在企业：选的用户必须是本企业的
     * @param userId 选的系统用户（可空）
     * @param name   填的外部人员姓名（不选用户时必填）
     * @return 这个人
     */
    public Person resolve(Long orgId, Long userId, String name) {
        var actor = FlashNotePermissionService.requireOrgUser();
        if (!actor.getOrgId().equals(orgId)) {
            throw new ServiceException(FlashNoteErrorCode.USER_NOT_FOUND);
        }
        if (userId != null) {
            SysUser user = sysUserService.getById(userId);
            if (user == null || !actor.getTenantId().equals(user.getTenantId()) || !Objects.equals(user.getOrgId(), orgId)) {
                throw new ServiceException(FlashNoteErrorCode.USER_NOT_FOUND);
            }
            return new Person(user.getUserId(), user.getRealName(), INTERNAL);
        }
        if (StrUtil.isBlank(name)) {
            throw new ServiceException(FlashNoteErrorCode.PERSON_REQUIRED);
        }
        return new Person(null, StrUtil.subPre(name.trim(), NAME_MAX), EXTERNAL);
    }
}
