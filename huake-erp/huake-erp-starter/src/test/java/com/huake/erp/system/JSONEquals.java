package com.huake.erp.system;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;

import java.util.Map;

/**
 * @author heyangyang
 * @since 2024-12-25
 */
public class JSONEquals {

    @Test
    public void test() {
        String jsonStr1 = "{\"scoreSetting\": {\"scoreInfo\": {\"scoreDay\": 5, \"enableSelfEvaluation\": true}, \"scoreList\": [{\"userId\": null, \"userName\": null, \"scoreRatio\": 10, \"scoringType\": 0, \"personnelType\": 0, \"scoreDeadline\": 2, \"allowViewScore\": true}, {\"userId\": 1764821875000782849, \"userName\": null, \"scoreRatio\": 90, \"scoringType\": 1, \"personnelType\": 3, \"scoreDeadline\": 4, \"allowViewScore\": true}], \"privilegeSetting\": {\"closePrivilegeScore\": true, \"rulePrivilegeUserList\": [{\"userId\": 1764821875000782849, \"userName\": \"大雷子\"}, {\"userId\": 1780882432166367234, \"userName\": \"测试\"}], \"openCustomPrivilegeScore\": true, \"finalGraderImmediateSuperior\": true}}, \"reviewSetting\": {\"firstReview\": {\"appealPeriod\": 10, \"reviewUserId\": 1764821875000782849, \"directSuperior\": true, \"reviewUserName\": \"大雷子\"}, \"secondReview\": {\"appealPeriod\": 20, \"reviewUserId\": 1764900033427320834, \"reviewUserName\": \"张晨_最终复审人\"}}, \"addSubtractScore\": {\"addScore\": 0.5, \"subtractScore\": 0.5}, \"assessmentLevelList\": [{\"scoreRangeBig\": 2.75, \"scoreRangeSmall\": 0.0, \"assessmentLevelName\": \"不合格\", \"assessmentCoefficient\": 0.0}, {\"scoreRangeBig\": 3.125, \"scoreRangeSmall\": 2.75, \"assessmentLevelName\": \"需要改进\", \"assessmentCoefficient\": 0.6}, {\"scoreRangeBig\": 3.375, \"scoreRangeSmall\": 3.125, \"assessmentLevelName\": \"需要提高\", \"assessmentCoefficient\": 0.8}, {\"scoreRangeBig\": 3.625, \"scoreRangeSmall\": 3.375, \"assessmentLevelName\": \"满足期望\", \"assessmentCoefficient\": 1.0}, {\"scoreRangeBig\": 3.875, \"scoreRangeSmall\": 3.625, \"assessmentLevelName\": \"部分超出期望\", \"assessmentCoefficient\": 1.2}, {\"scoreRangeBig\": 4.5, \"scoreRangeSmall\": 3.875, \"assessmentLevelName\": \"超出期望\", \"assessmentCoefficient\": 1.4}, {\"scoreRangeBig\": 5.0, \"scoreRangeSmall\": 4.5, \"assessmentLevelName\": \"杰出\", \"assessmentCoefficient\": 1.6}], \"examinationRuleBase\": {\"isFiveScore\": true, \"scoreSetting\": 5}, \"assessmentRuleSetting\": {\"ruleType\": 0, \"greaterThanOneHundred\": false}}";
        String jsonStr2 = "{\"scoreSetting\": {\"scoreInfo\": {\"scoreDay\": 5, \"enableSelfEvaluation\": true}, \"scoreList\": [{\"userId\": null, \"userName\": null, \"scoreRatio\": 10, \"scoringType\": 0, \"personnelType\": 0, \"scoreDeadline\": 2, \"allowViewScore\": true}, {\"userId\": 1764821875000782849, \"userName\": null, \"scoreRatio\": 90, \"scoringType\": 1, \"personnelType\": 3, \"scoreDeadline\": 4, \"allowViewScore\": true}], \"privilegeSetting\": {\"closePrivilegeScore\": true, \"rulePrivilegeUserList\": [{\"userId\": 1764821875000782849, \"userName\": \"大雷子\"}, {\"userId\": 1780882432166367234, \"userName\": \"测试\"}], \"openCustomPrivilegeScore\": true, \"finalGraderImmediateSuperior\": true}}, \"reviewSetting\": {\"firstReview\": {\"appealPeriod\": 10, \"reviewUserId\": 1764821875000782849, \"directSuperior\": true, \"reviewUserName\": \"大雷子\"}, \"secondReview\": {\"appealPeriod\": 20, \"reviewUserId\": 1764900033427320834, \"reviewUserName\": \"张晨_最终复审人\"}}, \"addSubtractScore\": {\"addScore\": 0.5, \"subtractScore\": 0.5}, \"assessmentLevelList\": [{\"scoreRangeBig\": 2.75, \"scoreRangeSmall\": 0.0, \"assessmentLevelName\": \"不合格\", \"assessmentCoefficient\": 0.0}, {\"scoreRangeBig\": 3.125, \"scoreRangeSmall\": 2.75, \"assessmentLevelName\": \"需要改进\", \"assessmentCoefficient\": 0.6}, {\"scoreRangeBig\": 3.375, \"scoreRangeSmall\": 3.125, \"assessmentLevelName\": \"需要提高\", \"assessmentCoefficient\": 0.8}, {\"scoreRangeBig\": 3.625, \"scoreRangeSmall\": 3.375, \"assessmentLevelName\": \"满足期望\", \"assessmentCoefficient\": 1.0}, {\"scoreRangeBig\": 3.875, \"scoreRangeSmall\": 3.625, \"assessmentLevelName\": \"部分超出期望\", \"assessmentCoefficient\": 1.2}, {\"scoreRangeBig\": 4.5, \"scoreRangeSmall\": 3.875, \"assessmentLevelName\": \"超出期望\", \"assessmentCoefficient\": 1.4}, {\"scoreRangeBig\": 5.0, \"scoreRangeSmall\": 4.5, \"assessmentLevelName\": \"杰出\", \"assessmentCoefficient\": 1.6}], \"examinationRuleBase\": {\"isFiveScore\": true, \"scoreSetting\": 5}, \"assessmentRuleSetting\": {\"ruleType\": 0, \"greaterThanOneHundred\": false}}";

        Gson gson = new Gson();
        String jsonStr1Normalized = gson.toJson(gson.fromJson(jsonStr1, Object.class));
        String jsonStr2Normalized = gson.toJson(gson.fromJson(jsonStr2, Object.class));

        boolean areEqual = jsonStr1Normalized.equals(jsonStr2Normalized);
        System.out.println("The two JSON strings are equal: " + areEqual);


        String json1 = "{\"name\":\"John\", \"age\":30}";
        String json2 = "{\"age\":30, \"name\":\"John\"}";

        gson = new Gson();
        Map<String, Object> map1 = gson.fromJson(jsonStr1, new TypeToken<Map<String, Object>>(){}.getType());
        Map<String, Object> map2 = gson.fromJson(jsonStr2, new TypeToken<Map<String, Object>>(){}.getType());

        // 序列化并比较
        String serializedMap1 = gson.toJson(map1);
        String serializedMap2 = gson.toJson(map2);

        System.out.println(serializedMap1.equals(serializedMap2)); // 输出 true
    }

}
