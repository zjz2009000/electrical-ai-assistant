package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.StartingMethod;
import org.springframework.stereotype.Service;

@Service
public class SvgDrawingService {
    public String render(DrawingSpec s) {
        String middle1 = s.startingMethod() == StartingMethod.VFD ? "VFD1" : "KM1";
        String middle2 = s.startingMethod() == StartingMethod.VFD ? "" : "FR1";
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="1120" height="790" viewBox="0 0 1120 790">
                  <style>text{font-family:Arial,'Microsoft YaHei',sans-serif;fill:#111}.title{font-size:22px;font-weight:bold}.label{font-size:16px}.small{font-size:13px}.wire{stroke:#111;stroke-width:2;fill:none}.device{stroke:#111;stroke-width:2;fill:#fff}.warn{fill:#fff7d6;stroke:#d97706}</style>
                  <rect x="20" y="20" width="1080" height="750" fill="white" stroke="#111" stroke-width="2"/>
                  <text x="50" y="60" class="title">%s</text>
                  <text x="50" y="88" class="small">图号: %s　版本: %s　标准配置: %s</text>
                  <text x="50" y="120" class="label">主回路 %d V / %d Hz　负荷 %.1f kW　启动方式 %s</text>
                  <line x1="100" y1="200" x2="250" y2="200" class="wire"/>
                  <rect x="250" y="165" width="120" height="70" class="device"/><text x="292" y="207" class="label">QF1</text>
                  <line x1="370" y1="200" x2="450" y2="200" class="wire"/>
                  <rect x="450" y="165" width="120" height="70" class="device"/><text x="488" y="207" class="label">%s</text>
                  %s
                  <line x1="%d" y1="200" x2="820" y2="200" class="wire"/>
                  <circle cx="875" cy="200" r="55" class="device"/><text x="848" y="195" class="label">M1</text><text x="836" y="218" class="small">%.1f kW</text>
                  <line x1="875" y1="255" x2="875" y2="300" class="wire"/><text x="887" y="295" class="small">PE</text>
                  <rect x="60" y="360" width="1000" height="250" class="device"/>
                  <text x="80" y="392" class="title">控制与反馈需求</text>
                  <text x="90" y="430" class="label">控制电源: %d V</text>
                  <text x="90" y="465" class="label">就地: %s　远程/DCS: %s　急停: %s　消防联锁: %s</text>
                  <text x="90" y="500" class="label">运行反馈: %s　故障反馈: %s　远方状态: %s</text>
                  <rect x="60" y="640" width="1000" height="90" class="warn"/><text x="80" y="674" class="label">状态: 工程预览。阻断问题未确认前，不得作为施工图签发。</text>
                  <text x="80" y="704" class="small">本预览由确定性模板生成；保护整定、短路能力、电缆选型和安全功能必须由电气工程师确认。</text>
                </svg>
                """.formatted(
                esc(s.title()), esc(s.drawingNumber()), esc(s.revision()), esc(s.standardProfile()), s.voltageV(), s.frequencyHz(), s.ratedPowerKw(), s.startingMethod(), middle1,
                middle2.isEmpty() ? "" : "<line x1=\"570\" y1=\"200\" x2=\"650\" y2=\"200\" class=\"wire\"/><rect x=\"650\" y=\"165\" width=\"120\" height=\"70\" class=\"device\"/><text x=\"690\" y=\"207\" class=\"label\">" + middle2 + "</text>",
                middle2.isEmpty() ? 570 : 770, s.ratedPowerKw(), s.controlVoltageV(), yes(s.localControl()), yes(s.remoteControl()), yes(s.emergencyStop()), yes(s.fireInterlock()), yes(s.runFeedback()), yes(s.faultFeedback()), yes(s.remoteModeFeedback())
        );
    }

    private String yes(Boolean value) { return Boolean.TRUE.equals(value) ? "是" : "否"; }
    private String esc(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
}
