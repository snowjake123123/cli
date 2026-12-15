package com.huake.erp.workflow.util;

import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnBounds;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnProcess;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnShape;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnWayPoint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BpmnParseUtilTest {

    @Test
    void parsesDecimalCoordinates() {
        BpmnProcess process = BpmnParseUtil.parse("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                             xmlns:omgdc="http://www.omg.org/spec/DD/20100524/DC"
                             xmlns:di="http://www.omg.org/spec/DD/20100524/DI">
                  <process id="Process_1">
                    <startEvent id="StartEvent_1">
                      <outgoing>Flow_1</outgoing>
                    </startEvent>
                    <endEvent id="EndEvent_1">
                      <incoming>Flow_1</incoming>
                    </endEvent>
                    <sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="EndEvent_1" />
                  </process>
                  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
                    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="Process_1">
                      <bpmndi:BPMNShape id="StartEvent_1_di" bpmnElement="StartEvent_1">
                        <omgdc:Bounds x="10.4" y="20.5" width="36.6" height="36.4" />
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="EndEvent_1_di" bpmnElement="EndEvent_1">
                        <omgdc:Bounds x="1032" y="245" width="36" height="36" />
                        <bpmndi:BPMNLabel>
                          <omgdc:Bounds x="1068.5" y="263" width="23" height="14" />
                        </bpmndi:BPMNLabel>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNEdge id="Flow_1_di" bpmnElement="Flow_1">
                        <di:waypoint x="100.5" y="200.4" />
                        <di:waypoint x="150.5" y="200.5" />
                      </bpmndi:BPMNEdge>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </definitions>
                """);

        BpmnShape startShape = process.getPlane().getShapes().get(0);
        assertEquals(10, startShape.getBounds().getX());
        assertEquals(21, startShape.getBounds().getY());
        assertEquals(37, startShape.getBounds().getWidth());
        assertEquals(36, startShape.getBounds().getHeight());

        BpmnBounds labelBounds = process.getPlane().getShapes().get(1).getLabel().getBounds();
        assertEquals(1069, labelBounds.getX());
        assertEquals(263, labelBounds.getY());
        assertEquals(23, labelBounds.getWidth());
        assertEquals(14, labelBounds.getHeight());

        List<BpmnWayPoint> wayPoints = process.getPlane().getEdges().get(0).getWayPointer();
        assertEquals(101, wayPoints.get(0).getX());
        assertEquals(200, wayPoints.get(0).getY());
        assertEquals(151, wayPoints.get(1).getX());
        assertEquals(201, wayPoints.get(1).getY());
    }
}
