import lombok.Builder;
import lombok.Data;

@Data
@Builder
class TestNotification {
    private boolean isRead;
}

public class Main {
    public static void main(String[] args) {
        TestNotification n = TestNotification.builder().isRead(false).build();
        System.out.println(n.isRead());
    }
}
