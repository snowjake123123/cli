//package com.huake.erp.co.entity;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import org.junit.jupiter.api.Test;
//
//import java.util.Date;
//
//import static org.junit.jupiter.api.Assertions.*;
//class CoConferenceBaseInfoTest {
//
//    @Test
//    void testGetterAndSetter() {
//        CoConferenceBaseInfo conference = new CoConferenceBaseInfo();
//
//        // 测试基本属性设置和获取
//        Long id = 1L;
//        String code = "CONF-001";
//        Integer status = 1;
//        Long conferenceType = 10L;
//        String conferenceTypeName = "年度会议";
//        Integer conferenceLevel = 2;
//        String conferenceTheme = "年度总结大会";
//        Long conferencePlace = 20L;
//        String conferencePlaceName = "第一会议室";
//        Integer earlyRemindMinute = 30;
//        String conferenceAgenda = "议程内容";
//        Long moderatorId = 30L;
//        String moderatorName = "张三";
//        Date appointmentStartTime = new Date();
//        Date appointmentEndTime = new Date(appointmentStartTime.getTime() + 3600000); // 1小时后
//        Integer notice = 1;
//        Date meetingStartTime = new Date();
//        Date meetingEndTime = new Date(meetingStartTime.getTime() + 3600000);
//        Long templateId = 40L;
//        Integer source = 0;
//        Long orgId = 50L;
//        String createName = "李四";
//        String cancelReason = "取消原因";
//        Long cancelBy = 60L;
//        Integer autoType = 1;
//
//        conference.setId(id);
//        conference.setCode(code);
//        conference.setStatus(status);
//        conference.setConferenceType(conferenceType);
//        conference.setConferenceTypeName(conferenceTypeName);
//        conference.setConferenceLevel(conferenceLevel);
//        conference.setConferenceTheme(conferenceTheme);
//        conference.setConferencePlace(conferencePlace);
//        conference.setConferencePlaceName(conferencePlaceName);
//        conference.setEarlyRemindMinute(earlyRemindMinute);
//        conference.setConferenceAgenda(conferenceAgenda);
//        conference.setModeratorId(moderatorId);
//        conference.setModeratorName(moderatorName);
//        conference.setAppointmentStartTime(appointmentStartTime);
//        conference.setAppointmentEndTime(appointmentEndTime);
//        conference.setNotice(notice);
//        conference.setMeetingStartTime(meetingStartTime);
//        conference.setMeetingEndTime(meetingEndTime);
//        conference.setTemplateId(templateId);
//        conference.setSource(source);
//        conference.setOrgId(orgId);
//        conference.setCreateName(createName);
//        conference.setCancelReason(cancelReason);
//        conference.setCancelBy(cancelBy);
//        conference.setAutoType(autoType);
//
//        // 验证属性值
//        assertEquals(id, conference.getId());
//        assertEquals(code, conference.getCode());
//        assertEquals(status, conference.getStatus());
//        assertEquals(conferenceType, conference.getConferenceType());
//        assertEquals(conferenceTypeName, conference.getConferenceTypeName());
//        assertEquals(conferenceLevel, conference.getConferenceLevel());
//        assertEquals(conferenceTheme, conference.getConferenceTheme());
//        assertEquals(conferencePlace, conference.getConferencePlace());
//        assertEquals(conferencePlaceName, conference.getConferencePlaceName());
//        assertEquals(earlyRemindMinute, conference.getEarlyRemindMinute());
//        assertEquals(conferenceAgenda, conference.getConferenceAgenda());
//        assertEquals(moderatorId, conference.getModeratorId());
//        assertEquals(moderatorName, conference.getModeratorName());
//        assertEquals(appointmentStartTime, conference.getAppointmentStartTime());
//        assertEquals(appointmentEndTime, conference.getAppointmentEndTime());
//        assertEquals(notice, conference.getNotice());
//        assertEquals(meetingStartTime, conference.getMeetingStartTime());
//        assertEquals(meetingEndTime, conference.getMeetingEndTime());
//        assertEquals(templateId, conference.getTemplateId());
//        assertEquals(source, conference.getSource());
//        assertEquals(orgId, conference.getOrgId());
//        assertEquals(createName, conference.getCreateName());
//        assertEquals(cancelReason, conference.getCancelReason());
//        assertEquals(cancelBy, conference.getCancelBy());
//        assertEquals(autoType, conference.getAutoType());
//    }
//
//    @Test
//    void testToString() {
//        CoConferenceBaseInfo conference = new CoConferenceBaseInfo();
//        conference.setId(1L);
//        conference.setCode("CONF-001");
//        conference.setConferenceTheme("年度总结大会");
//
//        String toStringResult = conference.toString();
//        assertNotNull(toStringResult);
//        assertTrue(toStringResult.contains("CoConferenceBaseInfo"));
//        assertTrue(toStringResult.contains("1"));
//        assertTrue(toStringResult.contains("CONF-001"));
//    }
//
//    @Test
//    void testEqualsAndHashCode() {
//        CoConferenceBaseInfo conference1 = new CoConferenceBaseInfo();
//        conference1.setId(1L);
//        conference1.setCode("CONF-001");
//
//        CoConferenceBaseInfo conference2 = new CoConferenceBaseInfo();
//        conference2.setId(1L);
//        conference2.setCode("CONF-001");
//
//        CoConferenceBaseInfo conference3 = new CoConferenceBaseInfo();
//        conference3.setId(2L);
//        conference3.setCode("CONF-002");
//
//        // 测试相等性
//        assertEquals(conference1, conference2);
//        assertEquals(conference1.hashCode(), conference2.hashCode());
//
//        // 测试不等性
//        assertNotEquals(conference1, conference3);
//        assertNotEquals(conference1.hashCode(), conference3.hashCode());
//
//        // 测试与自身的相等性
//        assertEquals(conference1, conference1);
//        assertEquals(conference1.hashCode(), conference1.hashCode());
//
//        // 测试与null的比较
//        assertNotEquals(null, conference1);
//
//        // 测试与不同类型的比较
//        assertNotEquals(conference1, new Object());
//    }
//
//    @Test
//    void testJSONSerialization() throws Exception {
//        CoConferenceBaseInfo conference = new CoConferenceBaseInfo();
//        conference.setId(1L);
//        conference.setCode("CONF-001");
//        conference.setConferenceTheme("年度总结大会");
//        conference.setAppointmentStartTime(new Date());
//
//        ObjectMapper mapper = new ObjectMapper();
//        String json = mapper.writeValueAsString(conference);
//        CoConferenceBaseInfo deserialized = mapper.readValue(json, CoConferenceBaseInfo.class);
//
//        assertNotNull(deserialized);
//        assertEquals(conference.getId(), deserialized.getId());
//        assertEquals(conference.getCode(), deserialized.getCode());
//    }
//}