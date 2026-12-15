package com.huake.erp.user.controller;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.api.dto.UserSignContentDto;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysUserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户签名内容Controller
 *
 * @author 杨海生
 * @since 2025-7-25
 */
@Slf4j
@RestController
@RequestMapping("/user/signContent")
@Api(tags = "用户签名内容")
public class UserSignContentController {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysAccountService sysAccountService;

    @Resource
    private SysPostService sysPostService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    /**
     * 获取用户签名内容（包含用户信息、岗位信息、组织信息）
     *
     * @param userId 用户ID
     * @return 用户签名内容信息
     */
    @ApiOperation(value = "获取用户签名内容")
    @GetMapping("getUserSignContent")
    public BaseResult<UserSignContentDto> getUserSignContent(@RequestParam("userId") Long userId) {
        try {
            // 获取用户信息
            SysUser user = sysUserService.getById(userId);
            if (user == null) {
                return BaseResult.ofSuccess(null);
            }

            // 获取账户信息
            SysAccount account = null;
            if (user.getAccountId() != null) {
                account = sysAccountService.getById(user.getAccountId());
            }

            // 获取岗位信息
            List<SysPost> posts = sysPostService.getPostByUserIds(List.of(userId));
            String userPostCn = posts.stream()
                    .map(SysPost::getPostName)
                    .collect(Collectors.joining(","));
            String userPostEn = posts.stream()
                    .map(SysPost::getPostEnName)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.joining(","));

            // 获取组织信息
            SysOrganization organization = null;
            if (user.getOrgId() != null) {
                organization = sysOrganizationService.getById(user.getOrgId());
            }

            // 构建返回对象
            UserSignContentDto dto = UserSignContentDto.builder()
                    .userNameCn(StrUtil.nullToDefault(user.getRealName(), ""))
                    .userNameEn(StrUtil.nullToDefault(user.getUserEnName(), ""))
                    .userPostCn(userPostCn)
                    .userPostEn(userPostEn)
                    .phoneNumber(StrUtil.nullToDefault(user.getPhoneNumber(), ""))
                    .contactNumber(account != null ? StrUtil.nullToDefault(account.getAccountPhone(), "") : "")
                    .whatsapp(account != null ? StrUtil.nullToDefault(account.getSocialWhatsapp(), "") : "")
                    .wechat(account != null ? StrUtil.nullToDefault(account.getSocialWechat(), "") : "")
                    .skype("")
                    .qq(account != null ? StrUtil.nullToDefault(account.getSocialQq(), "") : "")
                    .facebook(account != null ? StrUtil.nullToDefault(account.getSocialFacebook(), "") : "")
                    .linkedin(account != null ? StrUtil.nullToDefault(account.getSocialLinkedin(), "") : "")
                    .twitter(account != null ? StrUtil.nullToDefault(account.getSocialTwitter(), "") : "")
                    .orgName(organization != null ? StrUtil.nullToDefault(organization.getOrgName(), "") : "")
                    .orgNameEn(organization != null ? StrUtil.nullToDefault(organization.getOrgNameEn(), "") : "")
                    .website(organization != null ? StrUtil.nullToDefault(organization.getWebsite(), "") : "")
                    .addressCn(organization != null ? StrUtil.nullToDefault(organization.getAddressCn(), "") : "")
                    .addressEn(organization != null ? StrUtil.nullToDefault(organization.getAddressEn(), "") : "")
                    .postCode(organization != null ? StrUtil.nullToDefault(organization.getPostCode(), "") : "")
                    .build();

            return BaseResult.ofSuccess(dto);
        } catch (Exception e) {
            log.error("获取用户签名内容失败, userId: {}", userId, e);
            return BaseResult.ofFail(UserErrorCode.E12059);
        }
    }
}
