import os
import re

backend_dir = r"c:\Users\nayan\Desktop\nt-project\inkwell-backend"
for root, _, files in os.walk(backend_dir):
    for file in files:
        if file == "application.yml":
            filepath = os.path.join(root, file)
            with open(filepath, 'r', encoding='utf-8') as f:
                content = f.read()
            
            new_content = content.replace("fetch-registry: false", "fetch-registry: true")
            
            if new_content != content:
                with open(filepath, 'w', encoding='utf-8') as f:
                    f.write(new_content)
                print(f"Updated {filepath}")
