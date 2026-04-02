from pydantic import BaseModel
from datetime import datetime


class ReplayJobCreate(BaseModel):
    case_id: str
    target_app_id: str
    environment: str | None = None
    concurrency: int = 1
    delay_ms: int = 0
    override_host: str | None = None
    ignore_fields: list[str] | None = None  # field names to ignore in diff
    webhook_url: str | None = None  # POST here when job finishes
    notify_type: str | None = None   # generic (default) / dingtalk / wecom
    created_by: str | None = None


class ReplayJobOut(BaseModel):
    id: str
    case_id: str
    target_app_id: str
    environment: str | None
    status: str
    total_count: int
    sent_count: int
    success_count: int
    fail_count: int
    concurrency: int
    delay_ms: int
    override_host: str | None
    ignore_fields: list[str] | None
    webhook_url: str | None
    notify_type: str | None
    started_at: datetime | None
    finished_at: datetime | None
    created_at: datetime

    model_config = {"from_attributes": True}


class ReplayResultOut(BaseModel):
    id: str
    job_id: str
    recording_id: str
    status: str | None
    original_response: str | None
    replayed_response: str | None
    diff_json: str | None
    diff_score: float | None
    error_message: str | None
    duration_ms: int | None
    replayed_at: datetime
    # Denormalized from Recording for display
    recording_path: str | None = None
    recording_entry_type: str | None = None

    model_config = {"from_attributes": True}


class ResultSummary(BaseModel):
    job_id: str
    status: str
    total_count: int
    success_count: int
    fail_count: int
    error_count: int
    pass_rate: float
