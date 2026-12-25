import static java.util.FormatProcessor.FMT;

void main() {
    int order = 7;
    System.out.println(FMT."Order %03d\{order}");
}
