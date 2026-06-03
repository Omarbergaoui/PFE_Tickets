package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Dto.AgentTaskDto;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class TaskSseEmitterService {

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    private final Map<String, AtomicInteger> unseenCount = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String agentId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        emitters.put(agentId, emitter);
        unseenCount.putIfAbsent(agentId, new AtomicInteger(0));

        emitter.onCompletion(() -> emitters.remove(agentId));
        emitter.onTimeout(()    -> emitters.remove(agentId));
        emitter.onError(e      -> emitters.remove(agentId));

        return emitter;
    }

    public void notifyGroup(String group, AgentTaskDto task) {
        emitters.forEach((agentId, emitter) -> {
            try {
                int count = unseenCount
                        .computeIfAbsent(agentId, k -> new AtomicInteger(0))
                        .incrementAndGet();

                emitter.send(SseEmitter.event()
                        .name("new-task")
                        .data(Map.of("task", task, "unseenCount", count)));

            } catch (IOException e) {
                emitters.remove(agentId);
            }
        });
    }

    public void markAllSeen(String agentId) {
        unseenCount.getOrDefault(agentId, new AtomicInteger(0)).set(0);

        SseEmitter emitter = emitters.get(agentId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("seen")
                        .data(Map.of("unseenCount", 0)));
            } catch (IOException e) {
                emitters.remove(agentId);
            }
        }
    }

    public int getUnseenCount(String agentId) {
        return unseenCount.getOrDefault(agentId, new AtomicInteger(0)).get();
    }
}