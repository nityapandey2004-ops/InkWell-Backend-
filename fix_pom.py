import os
paths = [
    r'c:\Users\nayan\Downloads\nt-project\inkwell-backend\inkwell-backend\comment-service\pom.xml',
    r'c:\Users\nayan\Downloads\nt-project\inkwell-backend\inkwell-backend\newsletter-service\pom.xml',
    r'c:\Users\nayan\Downloads\nt-project\inkwell-backend\inkwell-backend\notification-service\pom.xml'
]
bad_str = '''            <!-- RabbitMQ AMQP -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-amqp</artifactId>
        </dependency>
    </dependencies>'''
good_str = '    </dependencies>'
for p in paths:
    with open(p, 'r', encoding='utf-8') as f:
        content = f.read()
    
    # We want to replace the second occurrence (inside dependencyManagement).
    # Since replace replaces all, let's just reverse it for the specific bad block.
    # The bad block is inside dependencyManagement. Let's do a replace.
    new_content = content.replace(bad_str + '\n    </dependencyManagement>', good_str + '\n    </dependencyManagement>')
    
    with open(p, 'w', encoding='utf-8') as f:
        f.write(new_content)
