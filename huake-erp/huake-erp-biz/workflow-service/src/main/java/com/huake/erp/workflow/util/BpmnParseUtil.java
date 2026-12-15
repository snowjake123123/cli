package com.huake.erp.workflow.util;

import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnBounds;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnCondition;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnEdge;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnLabel;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnPlane;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnProcess;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnShape;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTaskParam;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnWayPoint;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dom4j.Attribute;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * BPMN文件解析 工具类
 *
 * @author wangkai
 * @since 2023-02-28
 */
@Slf4j
public final class BpmnParseUtil {

    private static final String BPMN_ELEMENT = "bpmnElement";

    private static final String HK_CONDITION = "hk_condition";

    private BpmnParseUtil() {
    }

    /**
     * 解析方法
     *
     * @param bpmn bpmn/xml格式文本
     * @return 流程
     * @throws RuntimeException 解析异常
     */
    public static BpmnProcess parse(String bpmn) throws ServiceException {
        Document document;
        try {
            document = DocumentHelper.parseText(bpmn);
        } catch (DocumentException e) {
            log.error(e.getMessage());
            throw new ServiceException(PcsErrorCode.E4222);
        }
        return parseProcess(document.getRootElement());
    }


    /**
     * 解析流程
     *
     * @param root 根节点
     * @return 流程对象
     */
    private static BpmnProcess parseProcess(Element root) {
        Element processElement = root.elements("process").get(0);
        BpmnProcess process = new BpmnProcess();
        process.setId(getAttributes(processElement, "id").get("id"));
        // 节点
        List<BpmnTask> tasks = parseTasks(processElement);
        process.setTasks(tasks);
        // 图
        process.setPlane(parsePlane(root, process));
        return process;
    }

    /**
     * 获取流程节点（不含序列流sequenceFlow）
     *
     * @param process 流程dom
     * @return 流程节点对象集合
     */
    private static List<BpmnTask> parseTasks(Element process) {
        List<BpmnTask> tasks = new ArrayList<>();
        List<Element> elements = process.elements();
        elements.forEach(element ->
                tasks.add(parseTask(element))
        );
        return tasks;
    }

    private static BpmnTask parseTask(Element element) {
        BpmnTask task = new BpmnTask();
        Map<String, String> attrs = getAttributes(element);
        task.setId(attrs.get("id"));
        task.setName(attrs.get("name"));
        task.setPrompt(attrs.get("hk_prompt"));
        task.setTag(element.getName());
        task.setDone(0);
        if (element.getName().equalsIgnoreCase("sequenceFlow")) {
            task.setSourceRef(attrs.get("sourceRef"));
            task.setTargetRef(attrs.get("targetRef"));
            task.setConditions(parseFlowCondition(element));
            return task;
        }
        task.setParam(getBpmnTaskParam(attrs));
        List<Element> incomingList = element.elements("incoming");
        task.setIncoming(incomingList.stream().map(Element::getText).collect(Collectors.joining(StrPool.COMMA)));

        List<Element> outgoingList = element.elements("outgoing");
        task.setOutgoing(outgoingList.stream().map(Element::getText).collect(Collectors.joining(StrPool.COMMA)));
        return task;
    }

    private static BpmnTaskParam getBpmnTaskParam(Map<String, String> attrs) {
        //自定义参数
        try {
            BpmnTaskParam param = new BpmnTaskParam();
            param.setAssignee(attrs.getOrDefault("hk_assignee", ""));
            param.setAssigneeType(Integer.valueOf(attrs.getOrDefault("hk_assignee_type", "0")));
            param.setProportion(Integer.valueOf(attrs.getOrDefault("hk_proportion", "0")));
            param.setInterceptor(attrs.getOrDefault("hk_interceptor", StringUtils.EMPTY));
            param.setFrontTrigger(attrs.getOrDefault("hk_front_trigger", StringUtils.EMPTY));
            param.setRearTrigger(attrs.getOrDefault("hk_rear_trigger", StringUtils.EMPTY));
            param.setPrompt(attrs.getOrDefault("hk_prompt", StringUtils.EMPTY));
            param.setAssigneeAbnormal(attrs.getOrDefault("hk_assignee_abnormal", StringUtils.EMPTY));
            param.setCcUser(attrs.getOrDefault("hk_cc_user", StringUtils.EMPTY));
            return param;
        } catch (NumberFormatException e) {
            throw new ServiceException(PcsErrorCode.E4223);
        }
    }

    /**
     * 获取流条件
     *
     * @param taskElement 流节点dom
     * @return 流条件对象集合
     */
    private static List<BpmnCondition> parseFlowCondition(Element taskElement) {
        Map<String, String> attrs = getAttributes(taskElement, HK_CONDITION);
        Map<String, String> priority = getAttributes(taskElement, "priority");
        if (!attrs.containsKey(HK_CONDITION)) {
            return new ArrayList<>();
        }
        String conditionStr = attrs.get(HK_CONDITION);
        if (StringUtils.isEmpty(conditionStr)) {
            return new ArrayList<>();
        }
        JSONArray jsonArray = JSONUtil.parseArray(conditionStr);
        List<BpmnCondition> conditions = new ArrayList<>();
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject condition = jsonArray.getJSONObject(i);

            BpmnCondition bpmnCondition = new BpmnCondition();
            bpmnCondition.setVariable(condition.getStr("variable"));
            bpmnCondition.setSymbol(condition.getStr("symbol"));
            bpmnCondition.setValue(condition.getStr("value"));
            // 解析优先级（可选），数值越大优先级越高，默认0
            try {
                if (priority.containsKey("priority")) {
                    bpmnCondition.setPriority(Integer.parseInt(priority.get("priority")));
                }
            } catch (Exception e) {
                // ignore priority parse errors, fallback to null
            }
            conditions.add(bpmnCondition);
        }
        return conditions;
    }

    /**
     * 获取图坐标信息
     *
     * @param root    根节点
     * @param process 流程对象
     * @return 图对象
     */
    private static BpmnPlane parsePlane(Element root, BpmnProcess process) {
        List<Element> planeElements = root.element("BPMNDiagram").elements("BPMNPlane");
        for (Element planeElement : planeElements) {
            Map<String, String> attrs = getAttributes(planeElement, "id", BPMN_ELEMENT);
            if (process.getId().equals(attrs.get(BPMN_ELEMENT))) {
                BpmnPlane plane = new BpmnPlane();
                plane.setId(attrs.get("id"));
                plane.setShapes(parseShapes(planeElement));
                plane.setEdges(parseEdges(planeElement));
                return plane;
            }
        }
        return null;
    }

    /**
     * 获取节点坐标信息
     *
     * @param planeElement 图dom
     * @return 节点图对象集合
     */
    private static List<BpmnShape> parseShapes(Element planeElement) {
        List<BpmnShape> shapes = new ArrayList<>();

        List<Element> shapeElements = planeElement.elements("BPMNShape");
        shapeElements.forEach(shapeElement -> {
            BpmnShape shape = new BpmnShape();
            Map<String, String> attrs = getAttributes(shapeElement, "id", BPMN_ELEMENT);
            shape.setId(attrs.get("id"));
            shape.setTargetId(attrs.get(BPMN_ELEMENT));
            shape.setBounds(parseBounds(shapeElement));
            shape.setLabel(parseLabels(shapeElement));
            shapes.add(shape);
        });
        return shapes;
    }

    /**
     * 获取序列流坐标信息
     *
     * @param planeElement 图dom
     * @return 流图对象集合
     */
    private static List<BpmnEdge> parseEdges(Element planeElement) {
        List<BpmnEdge> edges = new ArrayList<>();

        List<Element> edgeElements = planeElement.elements("BPMNEdge");
        edgeElements.forEach(edgeElement -> {
            BpmnEdge edge = new BpmnEdge();
            Map<String, String> attrs = getAttributes(edgeElement, "id", BPMN_ELEMENT);
            edge.setId(attrs.get("id"));
            edge.setTargetId(attrs.get(BPMN_ELEMENT));
            edge.setWayPointer(parseWayPointer(edgeElement));
            edge.setLabel(parseLabels(edgeElement));
            edges.add(edge);
        });
        return edges;
    }

    /**
     * 获取文本坐标信息
     *
     * @param parent 父节点dom
     * @return 文本对象
     */
    private static BpmnLabel parseLabels(Element parent) {
        BpmnLabel label = new BpmnLabel();
        Element labelEle = parent.element("BPMNLabel");
        if (labelEle == null) {
            return null;
        }
        label.setBounds(parseBounds(labelEle));
        return label;
    }

    /**
     * 获取坐标信息
     *
     * @param parent 父节点dom
     * @return 坐标对象
     */
    private static BpmnBounds parseBounds(Element parent) {
        BpmnBounds bounds = new BpmnBounds();
        Element element = parent.element("Bounds");
        if (element == null) {
            return null;
        }
        Map<String, String> attrs = getAttributes(element);
        bounds.setX(parseCoordinate(attrs.get("x")));
        bounds.setY(parseCoordinate(attrs.get("y")));
        bounds.setWidth(parseCoordinate(attrs.get("width")));
        bounds.setHeight(parseCoordinate(attrs.get("height")));
        return bounds;
    }

    /**
     * 获取流坐标信息
     *
     * @param edgeElement 流dom
     * @return 流坐标对象集合
     */
    private static List<BpmnWayPoint> parseWayPointer(Element edgeElement) {
        List<BpmnWayPoint> wayPointers = new ArrayList<>();

        List<Element> waypointElements = edgeElement.elements("waypoint");
        waypointElements.forEach(waypointElement -> {
            Map<String, String> attrs = getAttributes(waypointElement, "x", "y");
            BpmnWayPoint wayPointer = new BpmnWayPoint();
            wayPointer.setX(parseCoordinate(attrs.get("x")));
            wayPointer.setY(parseCoordinate(attrs.get("y")));
            wayPointers.add(wayPointer);
        });
        return wayPointers;
    }

    private static int parseCoordinate(String value) {
        return new BigDecimal(value).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /**
     * 获取指定属性
     *
     * @param element   dom
     * @param attrNames 属性名，可为空
     * @return 属性名: 值
     */
    private static Map<String, String> getAttributes(Element element, String... attrNames) {
        Map<String, String> attrs = new HashMap<>();
        if (!ArrayUtil.isEmpty(attrNames)) {
            for (String attrName : attrNames) {
                if (Objects.nonNull(element.attribute(attrName))) {
                    attrs.put(attrName, element.attribute(attrName).getValue());
                }
            }
            return attrs;
        }
        Iterator<Attribute> it = element.attributeIterator();
        while (it.hasNext()) {
            Attribute attribute = it.next();
            attrs.put(attribute.getName(), attribute.getValue());
        }
        return attrs;
    }

}
