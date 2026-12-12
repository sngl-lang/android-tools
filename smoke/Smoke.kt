package smoke

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import kotlinx.serialization.Serializable

// Each plugin leaves a mark the smoke test looks for: the serialization
// plugin writes Route$$serializer, and the compose plugin adds a Composer
// parameter to Counter.

@Serializable
data class Route(val id: Int)

@Composable
fun Counter(start: Int): Int {
    val count = mutableStateOf(start)
    return count.value + Route(1).id
}

fun describe(): String = java.lang.String.valueOf(Route(2))

// media3's packages are annotated @NonNullApi, so implementing one of its Java
// interfaces makes kotlinc read Java package annotations.
object Listener : androidx.media3.common.Player.Listener {
    override fun onIsPlayingChanged(isPlaying: Boolean) {}
}
