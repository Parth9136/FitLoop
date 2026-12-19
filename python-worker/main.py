import json
import os
import threading
from contextlib import asynccontextmanager
from html import escape
from pathlib import Path

from fastapi import FastAPI
from fastapi.responses import FileResponse
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel

BASE_DIR = Path(__file__).resolve().parent
OUTPUT_DIR = BASE_DIR / "output"
OUTPUT_DIR.mkdir(exist_ok=True)

KAFKA_ENABLED = os.getenv("KAFKA_ENABLED", "false").lower() == "true"
KAFKA_BOOTSTRAP_SERVERS = os.getenv("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092")
REQUESTED_TOPIC = os.getenv("KAFKA_TRYON_REQUESTED_TOPIC", "tryon.requested")
READY_TOPIC = os.getenv("KAFKA_TRYON_READY_TOPIC", "tryon.ready")
WORKER_PUBLIC_URL = os.getenv("WORKER_PUBLIC_URL", "http://localhost:8090")


class RenderRequest(BaseModel):
    jobId: int
    avatarId: int
    avatarPhotoUrl: str | None = None
    colourHex: str | None = "#7B2338"
    size: str | None = "M"
    sceneId: str | None = "festival"


SCENE_GRADIENTS = {
    "festival": ("#fff4e6", "#f0d7c6"),
    "wedding": ("#fff8f2", "#e9d5dd"),
    "office": ("#f2f6f8", "#dce8ee"),
    "casual": ("#f4f8f0", "#dfe9d8"),
}


def safe_colour(value: str | None) -> str:
    return value if value and value.startswith("#") and len(value) == 7 else "#7B2338"


def render_preview(event: RenderRequest | dict) -> tuple[str, float]:
    data = event.model_dump() if isinstance(event, RenderRequest) else event
    job_id = str(data.get("jobId", "preview"))
    colour = safe_colour(data.get("colourHex"))
    size = escape(str(data.get("size") or "M"))[:8]
    scene = str(data.get("sceneId") or "festival")
    start, end = SCENE_GRADIENTS.get(scene, SCENE_GRADIENTS["festival"])

    svg = f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 520" role="img" aria-label="AI try-on preview">
  <defs>
    <linearGradient id="scene" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{start}"/>
      <stop offset="1" stop-color="{end}"/>
    </linearGradient>
  </defs>
  <rect width="420" height="520" rx="30" fill="url(#scene)"/>
  <circle cx="210" cy="205" r="158" fill="#fff" opacity=".5"/>
  <path d="M138 58 L210 94 L282 58 L348 112 L314 176 L290 160 L302 452 L118 452 L130 160 L106 176 L72 112 Z" fill="{escape(colour)}"/>
  <path d="M138 58 Q210 126 282 58" fill="none" stroke="#f3d79a" stroke-width="9"/>
  <path d="M210 94 L210 452" stroke="#fff" stroke-opacity=".18" stroke-width="3"/>
  <text x="210" y="500" text-anchor="middle" font-family="sans-serif" font-size="18" fill="#6d1f36">{size} · AI preview · for reference only</text>
</svg>"""

    filename = f"{job_id}.svg"
    (OUTPUT_DIR / filename).write_text(svg, encoding="utf-8")
    confidence = 0.82 if scene in SCENE_GRADIENTS else 0.74
    return filename, confidence


def consume_tryon_requests(stop_event: threading.Event) -> None:
    if not KAFKA_ENABLED:
        return

    from kafka import KafkaConsumer, KafkaProducer

    consumer = KafkaConsumer(
        REQUESTED_TOPIC,
        bootstrap_servers=KAFKA_BOOTSTRAP_SERVERS,
        group_id="fitloop-python-worker",
        auto_offset_reset="earliest",
        value_deserializer=lambda raw: json.loads(raw.decode("utf-8")),
    )
    producer = KafkaProducer(
        bootstrap_servers=KAFKA_BOOTSTRAP_SERVERS,
        value_serializer=lambda value: json.dumps(value).encode("utf-8"),
    )

    try:
        for message in consumer:
            if stop_event.is_set():
                break
            filename, confidence = render_preview(message.value)
            producer.send(READY_TOPIC, {
                "eventType": "TryOnReady",
                "jobId": message.value.get("jobId"),
                "previewUrl": f"{WORKER_PUBLIC_URL}/generated/{filename}",
                "confidence": confidence,
            })
            producer.flush()
    finally:
        consumer.close()
        producer.close()


@asynccontextmanager
async def lifespan(app: FastAPI):
    stop_event = threading.Event()
    thread = threading.Thread(target=consume_tryon_requests, args=(stop_event,), daemon=True)
    thread.start()
    yield
    stop_event.set()


app = FastAPI(title="FitLoop Try-On Worker", version="0.1.0", lifespan=lifespan)
app.mount("/generated", StaticFiles(directory=OUTPUT_DIR), name="generated")


@app.get("/health")
def health() -> dict:
    return {
        "status": "ok",
        "kafkaEnabled": KAFKA_ENABLED,
        "provider": "mock-diffusion-compatible-compositor",
    }


@app.post("/render")
def render(request: RenderRequest) -> dict:
    filename, confidence = render_preview(request)
    return {
        "previewUrl": f"{WORKER_PUBLIC_URL}/generated/{filename}",
        "confidence": confidence,
    }


@app.get("/generated/{filename}")
def generated(filename: str) -> FileResponse:
    return FileResponse(OUTPUT_DIR / filename, media_type="image/svg+xml")
