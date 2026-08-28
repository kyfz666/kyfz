"""In-memory task event broker for SSE.

Each subscriber gets an ``asyncio.Queue``; ``publish`` replays history first
(so a late subscriber still sees every event, matching the Java SseEmitter
behaviour) and then streams new events. Listeners that disconnect are GC'd by
the SSE route's ``finally`` block.
"""

from __future__ import annotations

import asyncio
from collections import defaultdict
from typing import DefaultDict

from app.schemas.task import TaskEvent


class TaskEventService:
    def __init__(self) -> None:
        self._history: DefaultDict[str, list[TaskEvent]] = defaultdict(list)
        self._listeners: DefaultDict[str, list[asyncio.Queue[TaskEvent]]] = defaultdict(list)

    def subscribe(self, task_id: str) -> asyncio.Queue[TaskEvent]:
        """Return a queue pre-seeded with history; new events will be put into it."""
        queue: asyncio.Queue[TaskEvent] = asyncio.Queue()
        for event in self._history[task_id]:
            queue.put_nowait(event)
        self._listeners[task_id].append(queue)
        return queue

    def unsubscribe(self, task_id: str, queue: asyncio.Queue[TaskEvent]) -> None:
        listeners = self._listeners[task_id]
        if queue in listeners:
            listeners.remove(queue)

    async def publish(self, task_id: str, event: TaskEvent) -> None:
        """Record event in history and push to all live listeners."""
        self._history[task_id].append(event)
        for queue in list(self._listeners[task_id]):
            queue.put_nowait(event)

    def events(self, task_id: str) -> list[TaskEvent]:
        return list(self._history[task_id])


# Singleton — holds SSE state for the lifetime of the process.
task_event_service = TaskEventService()
