//package com.huake.erp.system;
//
//import com.alibaba.fastjson2.JSON;
//import com.alibaba.fastjson2.JSONArray;
//import com.alibaba.fastjson2.JSONObject;
//import com.google.common.collect.Lists;
//import com.huake.erp.hr.vo.req.rule.AssessmentRuleSetting;
//import com.huake.erp.hr.vo.req.rule.PerfAddSubtractScoreVo;
//import com.huake.erp.hr.vo.req.rule.PerfAssessmentLevelVo;
//import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleBaseVo;
//import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
//import com.huake.erp.hr.vo.req.rule.PerfReviewFirstVo;
//import com.huake.erp.hr.vo.req.rule.PerfReviewSecondVo;
//import com.huake.erp.hr.vo.req.rule.PerfReviewSettingVo;
//import com.huake.erp.hr.vo.req.rule.PerfRulePrivilegeVo;
//import com.huake.erp.hr.vo.req.rule.PerfScoreInfoVo;
//import com.huake.erp.hr.vo.req.rule.PerfScoreSettingVo;
//import com.huake.erp.model.base.constants.NumberConstants;
//import org.junit.Test;
//
//import java.util.List;
//
///**
// * @author heyangyang
// * @since 2024-12-17
// */
//public class RuleDataTest {
//
//    @Test
//    public void test(){
//        PerfExaminationRuleData ruleData = new PerfExaminationRuleData();
//
//        PerfExaminationRuleBaseVo baseVo = new PerfExaminationRuleBaseVo();
//        baseVo.setIsFiveScore(true);
////        baseVo.setScoreSetting(BigDecimal.ZERO);
//        ruleData.setExaminationRuleBase(baseVo);
//
//        AssessmentRuleSetting ruleSetting = new AssessmentRuleSetting();
//        ruleSetting.setRuleType(0);
//        ruleSetting.setGreaterThanOneHundred(false);
//        ruleData.setAssessmentRuleSetting(ruleSetting);
//
//        // 考核等级设置
//        ruleData.setAssessmentLevelList(getScoreList());
//
//        PerfScoreSettingVo scoreSettingVo = new PerfScoreSettingVo();
//        scoreSettingVo.setScoreList(Lists.newArrayList());
//
//        PerfScoreInfoVo scoreInfoVo = new PerfScoreInfoVo();
//        scoreInfoVo.setEnableSelfEvaluation(true);
////        scoreInfoVo.setScoreDay(100);
//        scoreSettingVo.setScoreInfo(scoreInfoVo);
//
//        PerfRulePrivilegeVo perfRulePrivilegeVo = new PerfRulePrivilegeVo();
//        perfRulePrivilegeVo.setFinalGraderImmediateSuperior(true);
//        perfRulePrivilegeVo.setClosePrivilegeScore(false);
//        perfRulePrivilegeVo.setOpenCustomPrivilegeScore(false);
////        PerfRulePrivilegeUserVo userVo = new PerfRulePrivilegeUserVo();
////        userVo.setUserId(111L);
////        userVo.setUserName("张三");
//        perfRulePrivilegeVo.setRulePrivilegeUserList(Lists.newArrayList());
//        scoreSettingVo.setPrivilegeSetting(perfRulePrivilegeVo);
//
//        ruleData.setScoreSetting(scoreSettingVo);
//
//        PerfAddSubtractScoreVo subtractScoreVo = new PerfAddSubtractScoreVo();
//        subtractScoreVo.setAddScore(NumberConstants.DECIMAL_ZERO_POINT_FIVE);
//        subtractScoreVo.setSubtractScore(NumberConstants.DECIMAL_ZERO_POINT_FIVE);
//        ruleData.setAddSubtractScore(subtractScoreVo);
//
//        PerfReviewSettingVo reviewSettingVo = new PerfReviewSettingVo();
//        PerfReviewFirstVo firstVo = new PerfReviewFirstVo();
//        firstVo.setDirectSuperior(true);
////        firstVo.setReviewUserId(111L);
//        firstVo.setReviewUserName("");
//        firstVo.setAppealPeriod(10);
//
//        reviewSettingVo.setFirstReview(firstVo);
//
//        PerfReviewSecondVo secondVo = new PerfReviewSecondVo();
////        secondVo.setReviewUserId();
//        secondVo.setReviewUserName("");
//        secondVo.setAppealPeriod(20);
//        reviewSettingVo.setSecondReview(secondVo);
//        ruleData.setReviewSetting(reviewSettingVo);
//
//        System.out.println(JSON.toJSONString(ruleData));
//    }
//
//
//    private List<PerfAssessmentLevelVo> getScoreList() {
//        String ruleJson = "[\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 2.75,\n" +
//                "            \"scoreRangeSmall\": 0,\n" +
//                "            \"assessmentLevelName\": \"不合格\",\n" +
//                "            \"assessmentCoefficient\": 0\n" +
//                "        },\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 3.125,\n" +
//                "            \"scoreRangeSmall\": 2.75,\n" +
//                "            \"assessmentLevelName\": \"需要改进\",\n" +
//                "            \"assessmentCoefficient\": 0.6\n" +
//                "        },\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 3.375,\n" +
//                "            \"scoreRangeSmall\": 3.125,\n" +
//                "            \"assessmentLevelName\": \"需要提高\",\n" +
//                "            \"assessmentCoefficient\": 0.8\n" +
//                "        },\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 3.625,\n" +
//                "            \"scoreRangeSmall\": 3.375,\n" +
//                "            \"assessmentLevelName\": \"满足期望\",\n" +
//                "            \"assessmentCoefficient\": 1\n" +
//                "        },\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 3.875,\n" +
//                "            \"scoreRangeSmall\": 3.625,\n" +
//                "            \"assessmentLevelName\": \"部分超出期望\",\n" +
//                "            \"assessmentCoefficient\": 1.2\n" +
//                "        },\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 4.5,\n" +
//                "            \"scoreRangeSmall\": 3.875,\n" +
//                "            \"assessmentLevelName\": \"超出期望\",\n" +
//                "            \"assessmentCoefficient\": 1.4\n" +
//                "        },\n" +
//                "        {\n" +
//                "            \"scoreRangeBig\": 5,\n" +
//                "            \"scoreRangeSmall\": 4.5,\n" +
//                "            \"assessmentLevelName\": \"杰出\",\n" +
//                "            \"assessmentCoefficient\": 1.6\n" +
//                "        }\n" +
//                "    ]";
//
//
//
////        List<PerfScoreVo> result = Lists.newArrayList();
//////        PerfScoreVo perfScoreVo = new PerfScoreVo();
//////        perfScoreVo.setScoringType(0);
//////        perfScoreVo.setPersonnelType(0);
//////        perfScoreVo.setUserId(0L);
//////        perfScoreVo.setUserName("");
//////        perfScoreVo.setScoreRatio(0);
//////        perfScoreVo.setScoreDeadline(0);
//////        perfScoreVo.setAllowViewScore(false);
//////        result.add(perfScoreVo);
////        return result;
//        List<PerfAssessmentLevelVo> result = Lists.newArrayList();
//        JSONArray array = JSON.parseArray(ruleJson);
//        for (int i = 0; i < array.size(); i++) {
//            JSONObject jsonObject = array.getJSONObject(i);
//            PerfAssessmentLevelVo levelVo = new PerfAssessmentLevelVo();
//            levelVo.setScoreRangeSmall(jsonObject.getBigDecimal("scoreRangeSmall"));
//            levelVo.setScoreRangeBig(jsonObject.getBigDecimal("scoreRangeBig"));
//            levelVo.setAssessmentLevelName(jsonObject.getString("assessmentLevelName"));
//            levelVo.setAssessmentCoefficient(jsonObject.getBigDecimal("assessmentCoefficient"));
//            result.add(levelVo);
//        }
//        return result;
//    }
//
//}
