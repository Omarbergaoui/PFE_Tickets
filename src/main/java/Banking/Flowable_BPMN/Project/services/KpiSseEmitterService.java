package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Dto.PriorityKpiDto;
import Banking.Flowable_BPMN.Project.Dto.TicketKpiDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class KpiSseEmitterService {

    private final Map<String, List<SseEmitter>> periodEmitters = new ConcurrentHashMap<>();

    private final Map<String, List<SseEmitter>> statusEmitters = new ConcurrentHashMap<>();

    private final List<SseEmitter> priorityEmitters = new CopyOnWriteArrayList<>();

    public void addPriorityEmitter(SseEmitter emitter) {
        priorityEmitters.add(emitter);
        emitter.onCompletion(() -> priorityEmitters.remove(emitter));
        emitter.onTimeout(()    -> priorityEmitters.remove(emitter));
        emitter.onError(ex      -> priorityEmitters.remove(emitter));
    }

    public void notifyAllPriority(TicketKpiService kpiService) {
        push(priorityEmitters, "priority-kpi", kpiService.getPriorityKpi());
    }

    public void addEmitter(String period, SseEmitter emitter) {
        periodEmitters.computeIfAbsent(period, k -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> removeEmitter(periodEmitters, period, emitter));
        emitter.onTimeout(()    -> removeEmitter(periodEmitters, period, emitter));
        emitter.onError(ex      -> removeEmitter(periodEmitters, period, emitter));
    }

    public void notifyAll(TicketKpiService kpiService) {
        periodEmitters.forEach((period, list) -> {
            TicketKpiDto data = kpiService.getTicketKpi(period);
            push(list, "ticket-kpi", data);
        });
    }

    public void addStatusEmitter(String status, String period, SseEmitter emitter) {
        String key = status + ":" + period;
        statusEmitters.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> removeEmitter(statusEmitters, key, emitter));
        emitter.onTimeout(()    -> removeEmitter(statusEmitters, key, emitter));
        emitter.onError(ex      -> removeEmitter(statusEmitters, key, emitter));
    }

    public void notifyAllStatus(TicketKpiService kpiService) {
        statusEmitters.forEach((key, list) -> {
            String[] parts  = key.split(":");
            String status   = parts[0];
            String period   = parts[1];
            long count      = kpiService.countByStatusAndPeriod(status, period);
            push(list, "status-kpi", Map.of("status", status, "period", period, "count", count));
        });
    }


    private void removeEmitter(Map<String, List<SseEmitter>> map, String key, SseEmitter emitter) {
        List<SseEmitter> list = map.get(key);
        if (list != null) list.remove(emitter);
    }

    private void push(List<SseEmitter> list, String eventName, Object data) {
        List<SseEmitter> dead = new ArrayList<>();
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .data(data)
                        .reconnectTime(5_000));
            } catch (IOException e) {
                log.warn("[KPI-SSE] Emitter mort ({}) : {}", eventName, e.getMessage());
                dead.add(emitter);
            }
        }
        list.removeAll(dead);
    }
}