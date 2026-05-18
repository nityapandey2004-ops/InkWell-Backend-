import os
import re

backend_dir = r"c:\Users\nayan\Desktop\nt-project\inkwell-backend"
feign_pattern = re.compile(r'@FeignClient\(\s*name\s*=\s*"([^"]+)"\s*(?:,\s*url\s*=\s*"[^"]*")?\s*\)')

count = 0
for root, _, files in os.walk(backend_dir):
    for file in files:
        if file.endswith(".java"):
            filepath = os.path.join(root, file)
            with open(filepath, 'r', encoding='utf-8') as f:
                content = f.read()
            
            new_content = feign_pattern.sub(r'@FeignClient(name = "\1")', content)
            
            if new_content != content:
                with open(filepath, 'w', encoding='utf-8') as f:
                    f.write(new_content)
                count += 1
                print(f"Updated {filepath}")

print(f"Total files updated: {count}")
