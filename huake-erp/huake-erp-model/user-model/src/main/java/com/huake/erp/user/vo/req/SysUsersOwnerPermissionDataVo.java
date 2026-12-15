package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.KeywordVo;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 当前操作人的用户数据权限查询
 *
 * @author heyangyang
 * @since 2024-04-19
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class SysUsersOwnerPermissionDataVo extends KeywordVo {


    @Serial
    private static final long serialVersionUID = -3026473965613818706L;

}
