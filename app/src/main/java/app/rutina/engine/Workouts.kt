package app.rutina.engine

import app.rutina.data.AppState
import java.time.DayOfWeek
import java.time.LocalDate

data class Exercise(val id: String, val name: String, val sets: Int, val reps: String, val tip: String = "")

data class Workout(val id: String, val name: String, val focus: String, val exercises: List<Exercise>)

/**
 * Rutina de 5 días (Torso / Pierna / Empuje / Tirón / Pierna):
 * cada grupo muscular se entrena 2 veces por semana y la pierna NO se salta.
 */
object Workouts {
    val split = listOf(
        Workout(
            "upper", "Torso", "Pecho · espalda · hombro · brazos",
            listOf(
                Exercise("upper_bench", "Press banca", 4, "6-8", "Baja controlado, 2 seg"),
                Exercise("upper_row", "Remo con barra", 4, "8", "Espalda recta, tira al ombligo"),
                Exercise("upper_ohp", "Press militar mancuernas", 3, "10"),
                Exercise("upper_pulldown", "Jalón al pecho", 3, "10"),
                Exercise("upper_curl", "Curl bíceps", 3, "12"),
                Exercise("upper_tri", "Extensión tríceps en polea", 3, "12"),
            ),
        ),
        Workout(
            "legs_a", "Pierna A", "Cuádriceps · gemelos · core",
            listOf(
                Exercise("la_squat", "Sentadilla", 4, "6-8", "Profundidad: muslo paralelo al suelo"),
                Exercise("la_press", "Prensa", 3, "10"),
                Exercise("la_lunge", "Zancadas", 3, "10 por pierna"),
                Exercise("la_ext", "Extensión de cuádriceps", 3, "12"),
                Exercise("la_calf", "Gemelos de pie", 4, "15"),
                Exercise("la_plank", "Plancha", 3, "45 seg"),
            ),
        ),
        Workout(
            "push", "Empuje", "Pecho · hombro · tríceps",
            listOf(
                Exercise("push_incline", "Press inclinado mancuernas", 4, "8-10"),
                Exercise("push_ohp", "Press militar con barra", 3, "8"),
                Exercise("push_fly", "Cruce de poleas", 3, "12"),
                Exercise("push_lateral", "Elevaciones laterales", 4, "15"),
                Exercise("push_dips", "Fondos", 3, "al fallo"),
                Exercise("push_rope", "Tríceps con cuerda", 3, "12"),
            ),
        ),
        Workout(
            "pull", "Tirón", "Espalda · bíceps · hombro posterior",
            listOf(
                Exercise("pull_dl", "Peso muerto", 3, "5", "Técnica antes que peso"),
                Exercise("pull_chin", "Dominadas o jalón", 4, "8"),
                Exercise("pull_row", "Remo con mancuerna", 3, "10 por brazo"),
                Exercise("pull_face", "Face pull", 3, "15"),
                Exercise("pull_hammer", "Curl martillo", 3, "12"),
                Exercise("pull_curl", "Curl con barra", 3, "10"),
            ),
        ),
        Workout(
            "legs_b", "Pierna B", "Femoral · glúteo · abdomen",
            listOf(
                Exercise("lb_rdl", "Peso muerto rumano", 4, "8"),
                Exercise("lb_hip", "Hip thrust", 4, "10"),
                Exercise("lb_bulgarian", "Sentadilla búlgara", 3, "10 por pierna"),
                Exercise("lb_curl", "Curl femoral", 3, "12"),
                Exercise("lb_calf", "Gemelos sentado", 4, "15"),
                Exercise("lb_abs", "Elevación de piernas colgado", 3, "12"),
            ),
        ),
    )

    val finisher = Exercise("finisher", "Cinta inclinada (quema grasa)", 1, "10 min", "Opcional, al final")

    fun byId(id: String) = split.firstOrNull { it.id == id }

    /**
     * Toca el siguiente entreno de la rotación de esta semana. Si un día se salta,
     * el siguiente día hace el que faltó (así pierna nunca se pierde).
     */
    fun forDate(state: AppState, date: LocalDate): Workout {
        state.progress[date.toString()]?.workoutDone?.let { byId(it) }?.let { return it }
        val monday = date.with(DayOfWeek.MONDAY)
        var done = 0
        var d = monday
        while (d.isBefore(date)) {
            if (state.progress[d.toString()]?.workoutDone != null) done++
            d = d.plusDays(1)
        }
        return split[done % split.size]
    }
}
