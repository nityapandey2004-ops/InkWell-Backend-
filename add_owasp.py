import os
paths = [
    r'c:\Users\nayan\Downloads\nt-project\inkwell-backend\inkwell-backend\post-service\pom.xml',
    r'c:\Users\nayan\Downloads\nt-project\inkwell-backend\inkwell-backend\comment-service\pom.xml'
]
dep_str = '''
        <!-- OWASP HTML Sanitizer -->
        <dependency>
            <groupId>com.googlecode.owasp-java-html-sanitizer</groupId>
            <artifactId>owasp-java-html-sanitizer</artifactId>
            <version>20220608.1</version>
        </dependency>
'''

for p in paths:
    with open(p, 'r', encoding='utf-8') as f:
        content = f.read()
    
    # We want to insert it before the first </dependencies> inside the <dependencies> block (not the dependencyManagement one)
    # The safest way is to replace the first     </dependencies> with the dependency string +     </dependencies>
    new_content = content.replace('    </dependencies>', dep_str + '    </dependencies>', 1)
    
    with open(p, 'w', encoding='utf-8') as f:
        f.write(new_content)
