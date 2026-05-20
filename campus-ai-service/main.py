from fastapi import FastAPI, File, UploadFile, Form, HTTPException
from fastapi.middleware.cors import CORSMiddleware
import tempfile, os, sqlite3, json, io
import numpy as np

app = FastAPI(title="Campus AI Service", description="OCR, Face Recognition, and Audio transcription microservice")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

DB_PATH = "/app/data/face_embeddings.db"

def get_db():
    os.makedirs(os.path.dirname(DB_PATH), exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    conn.execute("""
        CREATE TABLE IF NOT EXISTS face_embeddings (
            student_id INTEGER PRIMARY KEY,
            embedding TEXT NOT NULL
        )
    """)
    conn.commit()
    return conn


# ── Health check ──────────────────────────────────────────────────────────────
@app.get("/health")
def health():
    return {"status": "ok"}


# ── OCR: image → raw text ─────────────────────────────────────────────────────
@app.post("/ocr")
async def ocr(file: UploadFile = File(...)):
    try:
        import pytesseract
        from PIL import Image

        contents = await file.read()
        img = Image.open(io.BytesIO(contents)).convert("RGB")
        raw_text = pytesseract.image_to_string(img)
        return {"rawText": raw_text.strip()}
    except ImportError:
        raise HTTPException(status_code=503, detail="pytesseract not available")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


# ── Face enrollment: studentId + image → store embedding ─────────────────────
@app.post("/enroll-face")
async def enroll_face(student_id: int = Form(...), file: UploadFile = File(...)):
    try:
        import face_recognition

        contents = await file.read()
        img_array = face_recognition.load_image_file(io.BytesIO(contents))
        encodings = face_recognition.face_encodings(img_array)
        if not encodings:
            raise HTTPException(status_code=400, detail="No face detected in image")

        embedding = json.dumps(encodings[0].tolist())
        conn = get_db()
        conn.execute(
            "INSERT OR REPLACE INTO face_embeddings (student_id, embedding) VALUES (?, ?)",
            (student_id, embedding)
        )
        conn.commit()
        conn.close()
        return {"success": True, "studentId": student_id}
    except ImportError:
        raise HTTPException(status_code=503, detail="face_recognition not available")
    except HTTPException:
        raise
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


# ── Face recognition: image → matched studentId ───────────────────────────────
@app.post("/recognize-face")
async def recognize_face(file: UploadFile = File(...)):
    try:
        import face_recognition

        contents = await file.read()
        img_array = face_recognition.load_image_file(io.BytesIO(contents))
        unknown_encodings = face_recognition.face_encodings(img_array)
        if not unknown_encodings:
            return {"matched": False, "studentId": None, "confidence": 0.0}

        unknown_enc = unknown_encodings[0]
        conn = get_db()
        rows = conn.execute("SELECT student_id, embedding FROM face_embeddings").fetchall()
        conn.close()

        best_match_id = None
        best_confidence = 0.0
        THRESHOLD = 0.55

        for student_id, emb_json in rows:
            known_enc = np.array(json.loads(emb_json))
            distance = face_recognition.face_distance([known_enc], unknown_enc)[0]
            confidence = float(1 - distance)
            if confidence > THRESHOLD and confidence > best_confidence:
                best_confidence = confidence
                best_match_id = student_id

        if best_match_id is not None:
            return {"matched": True, "studentId": best_match_id, "confidence": round(best_confidence, 3)}
        return {"matched": False, "studentId": None, "confidence": 0.0}
    except ImportError:
        raise HTTPException(status_code=503, detail="face_recognition not available")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


# ── Audio transcription: audio file → transcript ──────────────────────────────
@app.post("/summarize-audio")
async def summarize_audio(file: UploadFile = File(...)):
    try:
        import whisper

        contents = await file.read()
        suffix = os.path.splitext(file.filename or "audio.webm")[1] or ".webm"
        with tempfile.NamedTemporaryFile(delete=False, suffix=suffix) as tmp:
            tmp.write(contents)
            tmp_path = tmp.name

        model = whisper.load_model("base")
        result = model.transcribe(tmp_path)
        os.unlink(tmp_path)

        transcript = result.get("text", "").strip()
        duration   = result.get("segments", [{}])[-1].get("end", 0) if result.get("segments") else 0
        return {"transcript": transcript, "duration": round(float(duration), 1)}
    except ImportError:
        raise HTTPException(status_code=503, detail="whisper not available")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))
