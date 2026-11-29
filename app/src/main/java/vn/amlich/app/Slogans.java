package vn.amlich.app;

import java.util.Calendar;

public final class Slogans {
    private Slogans() {}
    static final String[] LIST = {"Thời gian là vàng bạc.", "Có công mài sắt, có ngày nên kim.", "Một nụ cười bằng mười thang thuốc bổ.",
            "Uống nước nhớ nguồn.", "Đi một ngày đàng, học một sàng khôn.", "Gieo suy nghĩ tốt, gặt ngày an lành.", "Kiến tha lâu cũng đầy tổ.",
            "Lá lành đùm lá rách.", "Sống chậm lại, yêu thương nhiều hơn.", "Không có việc gì khó, chỉ sợ lòng không bền.", "Ăn quả nhớ kẻ trồng cây.",
            "Hôm nay cố gắng, ngày mai nhẹ nhàng.", "Gia đình là nơi bình yên nhất.", "Tốt gỗ hơn tốt nước sơn.",
            "Một cây làm chẳng nên non, ba cây chụm lại nên hòn núi cao.", "Mỗi ngày là một món quà.",
            "Muốn đi nhanh hãy đi một mình, muốn đi xa hãy đi cùng nhau.", "Thất bại là mẹ thành công.", "Biết đủ là đủ.",
            "Cười lên, mọi chuyện rồi sẽ ổn.", "Học, học nữa, học mãi.", "Chậm mà chắc.", "Người với người sống để yêu nhau.",
            "Điều gì đến sẽ đến, hãy sống trọn hôm nay."};

    public static String forDay(int jd, String custom) {
        if (custom != null && !custom.trim().isEmpty()) return custom.trim();
        return LIST[jd % LIST.length];
    }

    /** Lời chào kèm tên người dùng (nếu có). */
    public static String greeting(android.content.Context c) {
        String n = Prefs.name(c).trim();
        return n.isEmpty() ? greeting() : greeting() + ", " + n;
    }

    public static String greeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) return "Đêm khuya bình yên";
        if (h < 11) return "Buổi sáng an lành";
        if (h < 13) return "Buổi trưa vui vẻ";
        if (h < 18) return "Buổi chiều thư thái";
        if (h < 22) return "Buổi tối ấm áp";
        return "Chúc ngủ ngon";
    }
}
