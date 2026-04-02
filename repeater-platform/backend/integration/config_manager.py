"""
Build and push repeater-config.json to target hosts.
"""
import asyncio
import json
from datetime import datetime
from models.application import Application
from models.recording import RepeaterConfig
from integration import ssh_executor


DEFAULT_CONFIG_TEMPLATE = {
    "pluginIdentities": ["http", "mybatis", "ibatis", "dubbo-provider", "dubbo-consumer"],
    "repeatIdentities": ["http", "dubbo-provider"],
    "httpEntrancePatterns": ["^/.*$"],
    "exceptionThreshold": 1000,
    "sampleRate": 10000,
    "useTtl": True,
    "degrade": False,
    "repeatConfig": {
        "type": "JSON",
        "matchStrategy": "DEFAULT"
    }
}


def build_config(
    plugins: list[str] | None = None,
    sampling_rate: float = 1.0,
    include_paths: list[str] | None = None,
    exclude_paths: list[str] | None = None,
) -> dict:
    """Build a repeater-config.json dict from user settings."""
    config = dict(DEFAULT_CONFIG_TEMPLATE)
    if plugins:
        config["pluginIdentities"] = plugins
    config["sampleRate"] = int(sampling_rate * 10000)
    if include_paths:
        config["includePaths"] = include_paths
    if exclude_paths:
        config["excludePaths"] = exclude_paths
    return config


async def push_config(app: Application, repeater_cfg: RepeaterConfig) -> None:
    """Push the stored repeater-config.json to the target host.
    Steps:
    1. Write config file via SFTP (persists across sandbox restarts).
    2. Call sandbox HTTP API pushConfig endpoint to update the live module.
    """
    import httpx
    from pathlib import Path
    module_home = str(Path(app.repeater_data_dir).parent.parent)
    remote_path = f"{module_home}/cfg/repeater-config.json"
    await asyncio.to_thread(
        ssh_executor.push_content,
        app,
        repeater_cfg.config_json,
        remote_path,
    )

    # Reload the live module by freeze → active cycle via sandbox management API.
    # This causes the Repeater module to re-read the config file we just wrote.
    import httpx
    mgr_base = (
        f"http://{app.ssh_host}:{app.sandbox_port}"
        f"/sandbox/default/module/http/sandbox-module-mgr"
    )
    try:
        async with httpx.AsyncClient(timeout=5) as client:
            await client.post(f"{mgr_base}/frozen", params={"ids": "repeater"})
            await client.post(f"{mgr_base}/active", params={"ids": "repeater"})
    except Exception:
        pass  # File push already succeeded; live reload failure is non-fatal


def get_default_config_json() -> str:
    return json.dumps(DEFAULT_CONFIG_TEMPLATE, indent=2)
