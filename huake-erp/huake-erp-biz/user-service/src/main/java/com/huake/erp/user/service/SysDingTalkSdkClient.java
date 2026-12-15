package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.aliyun.dingtalkcontact_1_0.models.GetOrgAuthInfoHeaders;
import com.aliyun.dingtalkcontact_1_0.models.GetOrgAuthInfoRequest;
import com.aliyun.dingtalkcontact_1_0.models.GetOrgAuthInfoResponse;
import com.aliyun.dingtalkoauth2_1_0.models.GetAccessTokenRequest;
import com.aliyun.dingtalkoauth2_1_0.models.GetAccessTokenResponse;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenRequest;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.user.vo.resp.SysDingTalkDeptDto;
import com.huake.erp.user.vo.resp.SysDingTalkMemberDto;
import com.huake.erp.user.vo.resp.SysDingTalkMemberListResultDto;
import com.huake.erp.user.vo.resp.SysDingTalkTokenResultDto;
import com.huake.erp.user.vo.resp.SysDingTalkUserInfoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 钉钉官方SDK适配层（混合模式）
 * <p>
 * 新版SDK（com.aliyun:dingtalk）用于OAuth2模块（getAccessToken、getUserToken）。
 * 通讯录API（部门列表、部门成员列表、用户详情、当前登录用户）通过RestTemplate + fastjson2调用
 * 新版API（api.dingtalk.com/v1.0/contact/），因为contact_1_0模块的SDK方法签名与预期不同。
 * 适配层对外统一返回轻量DTO，业务层不感知底层是SDK还是HTTP。
 *
 * @author lwk
 * @since 2026-07-22
 */
@Slf4j
@Component
public class SysDingTalkSdkClient {

    /**
     * 钉钉新版API基础域名
     */
    private static final String API_BASE = "https://oapi.dingtalk.com/";

    private static final String API_V2_VERSION = "topapi/v2/";

    /**
     * 获取部门子列表
     */
    private static final String URL_LIST_DEPARTMENT = API_BASE + API_V2_VERSION + "department/listsub";

    /**
     * 获取部门成员列表
     */
    private static final String URL_LIST_DEPT_USER = API_BASE + API_V2_VERSION + "user/list";

    /**
     * 获取当前登录用户
     */
    private static final String URL_GET_USER_ME = API_BASE + API_V2_VERSION + "user/getuserinfo";

    /**
     * OAuth2 SDK Client
     */
    private com.aliyun.dingtalkoauth2_1_0.Client oauth2Client;

    private com.aliyun.dingtalkcontact_1_0.Client contactClient;

    /**
     * 初始化OAuth2 SDK Client
     */
    @PostConstruct
    public void init() {
        try {
            Config config = new Config();
            config.protocol = "https";
            config.regionId = "central";
            this.oauth2Client = new com.aliyun.dingtalkoauth2_1_0.Client(config);
            this.contactClient = new com.aliyun.dingtalkcontact_1_0.Client(config);
            log.info("SysDingTalk SDK client initialized");
        } catch (Exception e) {
            log.error("SysDingTalk SDK client init failed", e);
        }
    }

    // ==================== 新版SDK调用（OAuth2模块） ====================

    /**
     * 获取企业AccessToken（凭证验证 + 通讯录API调用前提）
     *
     * @param clientId     钉钉应用Client ID
     * @param clientSecret 钉钉应用Client Secret
     * @return Token结果（accessToken + expireIn）
     */
    public SysDingTalkTokenResultDto getOrgAccessToken(String clientId, String clientSecret) {
        try {
            GetAccessTokenRequest request = new GetAccessTokenRequest();
            request.setAppKey(clientId);
            request.setAppSecret(clientSecret);
            GetAccessTokenResponse response = oauth2Client.getAccessToken(request);
            if (response.getStatusCode() != 200) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_CREDENTIAL_INVALID);
            }
            SysDingTalkTokenResultDto result = new SysDingTalkTokenResultDto();
            result.setAccessToken(response.getBody().getAccessToken());
            result.setExpireIn(response.getBody().getExpireIn().intValue());
            return result;
        } catch (TeaException e) {
            log.warn("SysDingTalk getOrgAccessToken TeaException, code={}, message={}", e.getCode(), e.getMessage());
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_CREDENTIAL_INVALID);
        } catch (Exception e) {
            log.error("SysDingTalk getOrgAccessToken error", e);
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_TOKEN_UNAVAILABLE);
        }
    }

    /**
     * 获取钉钉企业信息
     *
     * @param accessToken 钉钉应用accessToken
     * @param corpId      企业corpId
     * @return Token结果（accessToken + expireIn）
     */
    public String getOrgAuthInfo(String accessToken, String corpId) {
        try {
            GetOrgAuthInfoHeaders orgAuthInfoHeaders = new GetOrgAuthInfoHeaders();
            orgAuthInfoHeaders.xAcsDingtalkAccessToken = accessToken;
            GetOrgAuthInfoRequest getOrgAuthInfoRequest = new GetOrgAuthInfoRequest().setTargetCorpId(corpId);
            GetOrgAuthInfoResponse orgAuthInfoResponse = contactClient.getOrgAuthInfoWithOptions(getOrgAuthInfoRequest, orgAuthInfoHeaders, new RuntimeOptions());
            if (orgAuthInfoResponse.getStatusCode() != 200) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_API_FAILED);
            }
            return orgAuthInfoResponse.getBody().getOrgName();
        } catch (TeaException e) {
            log.warn("SysDingTalk getOrgAccessToken TeaException, code={}, message={}", e.getCode(), e.getMessage());
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_CREDENTIAL_INVALID);
        } catch (Exception e) {
            log.error("SysDingTalk getOrgAccessToken error", e);
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_TOKEN_UNAVAILABLE);
        }
    }

    /**
     * 用户OAuth Token交换（扫码登录）
     *
     * @param clientId     钉钉应用Client ID
     * @param clientSecret 钉钉应用Client Secret
     * @param authCode     钉钉回调授权码
     * @return 用户级AccessToken
     */
    public String getUserAccessToken(String clientId, String clientSecret, String authCode) {
        try {
            GetUserTokenRequest request = new GetUserTokenRequest();
            request.setClientId(clientId);
            request.setClientSecret(clientSecret);
            request.setCode(authCode);
            request.setGrantType("authorization_code");
            GetUserTokenResponse response = oauth2Client.getUserToken(request);
            return response.getBody().getAccessToken();
        } catch (TeaException e) {
            log.warn("SysDingTalk getUserAccessToken TeaException, code={}, message={}", e.getCode(), e.getMessage());
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_OAUTH_CODE_FAILED);
        } catch (Exception e) {
            log.error("SysDingTalk getUserAccessToken error", e);
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_OAUTH_CODE_FAILED);
        }
    }

    /**
     * 获取当前登录用户身份（HTTP调用 /contact/users/me）
     *
     * @param userAccessToken 用户级AccessToken
     * @return 用户身份信息
     */
    public SysDingTalkUserInfoDto getUserInfo(String userAccessToken, String authCode) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("access_token", userAccessToken);
        requestBody.put("code", authCode);
        HttpRequest request = HttpRequest.post(URL_LIST_DEPARTMENT).form(requestBody).timeout(NumberConstants.FIVE_THOUSAND);
        HttpResponse response = request.execute();
        JSONObject responseBody = JSON.parseObject(response.body());
        handleError(responseBody);
        SysDingTalkUserInfoDto info = new SysDingTalkUserInfoDto();
        info.setUnionId(responseBody.getString("unionId"));
        info.setUserId(responseBody.getString("userid"));
        info.setNick(responseBody.getString("name"));
        return info;
    }

    /**
     * 获取部门子列表（HTTP调用 /contact/departments）
     *
     * @param orgAccessToken 企业AccessToken
     * @param parentDeptId   父部门ID（根部门传"1"）
     * @return 部门列表结果
     */
    public List<SysDingTalkDeptDto> listDepartments(String orgAccessToken, Long parentDeptId) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("access_token", orgAccessToken);
        requestBody.put("dept_id", parentDeptId);
        HttpRequest request = HttpRequest.post(URL_LIST_DEPARTMENT).form(requestBody).timeout(NumberConstants.FIVE_THOUSAND);
        HttpResponse response = request.execute();
        JSONObject responseBody = JSON.parseObject(response.body());
        handleError(responseBody);
        List<SysDingTalkDeptDto> depts = new ArrayList<>();
        JSONArray resultArr = responseBody.getJSONArray("result");
        if (resultArr != null) {
            for (int i = 0; i < resultArr.size(); i++) {
                JSONObject item = resultArr.getJSONObject(i);
                SysDingTalkDeptDto dept = new SysDingTalkDeptDto();
                dept.setDeptId(item.getLong("dept_id"));
                dept.setName(item.getString("name"));
                dept.setParentId(item.getLong("parent_id"));
                depts.add(dept);
            }
        }
        return depts;
    }

    /**
     * 获取部门成员列表（HTTP调用 /contact/departments/{deptId}/users）
     *
     * @param orgAccessToken 企业AccessToken
     * @param deptId         部门ID
     * @return 成员列表结果
     */
    public SysDingTalkMemberListResultDto listDeptMembers(String orgAccessToken, Long deptId, Long cursor, Long size) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("access_token", orgAccessToken);
        requestBody.put("dept_id", deptId);
        requestBody.put("size", size);
        requestBody.put("cursor", cursor);
        HttpRequest request = HttpRequest.post(URL_LIST_DEPT_USER).form(requestBody).timeout(NumberConstants.FIVE_THOUSAND);
        HttpResponse response = request.execute();
        JSONObject responseBody = JSON.parseObject(response.body());
        handleError(responseBody);
        SysDingTalkMemberListResultDto result = new SysDingTalkMemberListResultDto();
        List<SysDingTalkMemberDto> members = new ArrayList<>();
        JSONObject resultObject = responseBody.getJSONObject("result");
        if (resultObject != null) {
            JSONArray userList = resultObject.getJSONArray("list");
            if (CollUtil.isNotEmpty(userList)) {
                for (int i = 0; i < userList.size(); i++) {
                    JSONObject item = userList.getJSONObject(i);
                    members.add(convertMember(item));
                }
            }
            result.setHasMore(resultObject.getBoolean("has_more"));
            result.setNextCursor(resultObject.getLong("next_cursor"));
        }
        result.setMembers(members);
        return result;
    }

    /**
     * 将JSON对象转换为成员DTO
     */
    private SysDingTalkMemberDto convertMember(JSONObject item) {
        SysDingTalkMemberDto member = new SysDingTalkMemberDto();
        member.setUserId(item.getString("userid"));
        member.setUnionId(item.getString("unionid"));
        member.setName(item.getString("name"));
        // 职位
        member.setTitle(item.getString("title"));
        // 手机号码
        member.setMobile(item.getString("mobile"));
        // 头像地址
        member.setAvatarUrl(item.getString("avatar"));
        // 是否激活了钉钉：true：是，false：不是
        member.setActive(item.getBoolean("active"));
        // 是否为企业的管理员：true：是，false：不是
        member.setAdmin(item.getBoolean("admin"));
        return member;
    }

    public void handleError(JSONObject responseBody) {
        if (Objects.isNull(responseBody)) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_API_FAILED);
        }
        Integer errcode = responseBody.getInteger("errcode");
        if (errcode == null) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_API_FAILED);
        }
        if (errcode == 0) {
            return;
        }
        switch (errcode) {
            case -1 -> throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYSTEM_BUSY);
            case 43007 -> throw new ServiceException(SysDingTalkErrorCode.DINGTALK_API_NO_AUTH);
            case 60003 -> throw new ServiceException(SysDingTalkErrorCode.DINGTALK_NOT_QUERY_DEPT);
            case 400002 -> throw new ServiceException(SysDingTalkErrorCode.DINGTALK_INVALID_PARAMETER);
            default -> throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED);
        }
    }
}
