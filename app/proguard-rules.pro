# Glance ActionCallback은 리플렉션으로 인자 없는 생성자를 찾아 만든다.
# R8/ProGuard가 이를 제거하거나 이름을 바꾸면 NoSuchMethodException이 난다.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }
