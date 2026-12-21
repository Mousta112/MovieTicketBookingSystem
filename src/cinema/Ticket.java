package cinema;

/** Both a plain fare and a decorated fare can be quoted through the same interface. */
public interface Ticket {
    int price();
    String description();

    /** The student reduction applies only to admission, before extras are added. */
    final class Admission implements Ticket {
        private final boolean student;
        private final Theater room;
        public Admission(Theater room, boolean student) {
            this.room = room;
            this.student = student;
        }
        public int price() { return student ? room.basePrice * 4 / 5 : room.basePrice; }
        public String description() { return student ? "Student" : "Standard"; }
    }
    /** Decorator adds a snack to an existing ticket after the discount is calculated. */
    final class Snack implements Ticket {
        private final Ticket admission;
        public Snack(Ticket admission) { this.admission = admission; }
        public int price() { return admission.price() + 35; }
        public String description() { return admission.description() + " + snack"; }
    }
}
