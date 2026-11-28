import asyncio
from contextlib import asynccontextmanager

import uvicorn
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from config import settings
from routes import search, keywords, recommend, index, summarize, autocomplete
from services.sync_service import sync_with_retry


@asynccontextmanager
async def lifespan(app: FastAPI):
    task = None
    if settings.SYNC_ON_STARTUP:
        # Don't block startup: the core service may not be up yet.
        task = asyncio.create_task(sync_with_retry())
    yield
    if task and not task.done():
        task.cancel()


app = FastAPI(title="AI Service", version="1.0.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins_list,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Include routes
app.include_router(search.router,       prefix="/ai", tags=["Search"])
app.include_router(keywords.router,     prefix="/ai", tags=["Keywords"])
app.include_router(recommend.router,    prefix="/ai", tags=["Recommend"])
app.include_router(index.router,        prefix="/ai", tags=["Index"])
app.include_router(summarize.router,    prefix="/ai", tags=["Summarize"])
app.include_router(autocomplete.router, prefix="/ai", tags=["Autocomplete"])


@app.get("/health", tags=["Health"])
async def health():
    return {"status": "UP", "service": settings.APP_NAME}


if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=settings.PORT, reload=False)
