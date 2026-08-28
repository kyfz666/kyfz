package com.example.aiproject.task;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TaskEventService {

    private final ConcurrentHashMap<UUID, CopyOnWriteArrayList<TaskEvent>> history = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public void publish(UUID taskId, TaskEvent event) {
        history.computeIfAbsent(taskId, ignored -> new CopyOnWriteArrayList<>()).add(event);
        var listeners = emitters.getOrDefault(taskId, new CopyOnWriteArrayList<>());
        listeners.removeIf(emitter -> !send(emitter, event));
    }

    public List<TaskEvent> events(UUID taskId) {
        return List.copyOf(history.getOrDefault(taskId, new CopyOnWriteArrayList<>()));
    }

    public SseEmitter subscribe(UUID taskId) {
        var emitter = new SseEmitter(0L);
        var listeners = emitters.computeIfAbsent(taskId, ignored -> new CopyOnWriteArrayList<>());
        listeners.add(emitter);
        emitter.onCompletion(() -> listeners.remove(emitter));
        emitter.onTimeout(() -> listeners.remove(emitter));
        events(taskId).forEach(event -> send(emitter, event));
        return emitter;
    }

    private boolean send(SseEmitter emitter, TaskEvent event) {
        try {
            emitter.send(SseEmitter.event().name("task").data(event));
            return true;
        } catch (IOException exception) {
            emitter.completeWithError(exception);
            return false;
        }
    }
}
