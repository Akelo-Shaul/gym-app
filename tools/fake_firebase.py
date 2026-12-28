#!/usr/bin/env python3
"""Prints a google-services.json that belongs to no project, to test the build with. The real one comes from the Firebase console."""
import json

print(json.dumps({
    "project_info": {"project_number": "123456789012", "project_id": "not-a-project"},
    "client": [{
        "client_info": {
            "mobilesdk_app_id": "1:123456789012:android:0123456789abcdef",
            "android_client_info": {"package_name": "app.gym.preview"},
        },
        "api_key": [{"current_key": "AIza" + "0" * 35}],
    }],
    "configuration_version": "1",
}, indent=2))
