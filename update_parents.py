import os
import re

root_dir = r'c:\Users\nayan\Desktop\nt-project main\inkwell-backend'
services = [
    'category-service', 'comment-service', 'notification-service', 
    'newsletter-service', 'media-service', 'audit-service', 
    'payment-service', 'eureka-server', 'gateway-api'
]

new_parent = """    <parent>
        <groupId>com.inkwell</groupId>
        <artifactId>inkwell-backend</artifactId>
        <version>1.0.0</version>
        <relativePath>../pom.xml</relativePath>
    </parent>"""

parent_pattern = re.compile(r'<parent>.*?</parent>', re.DOTALL)

for service in services:
    pom_path = os.path.join(root_dir, service, 'pom.xml')
    if os.path.exists(pom_path):
        with open(pom_path, 'r', encoding='utf-8') as f:
            content = f.read()
        
        new_content = parent_pattern.sub(new_parent, content, count=1)
        
        with open(pom_path, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated {pom_path}")
    else:
        print(f"Skipped {pom_path} (not found)")
