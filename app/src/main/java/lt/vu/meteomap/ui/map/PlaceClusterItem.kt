package lt.vu.meteomap.ui.map

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import lt.vu.meteomap.data.model.PlaceDto

data class PlaceClusterItem(
    val place: PlaceDto
) : ClusterItem {
    private val latLng = LatLng(place.coordinates.latitude, place.coordinates.longitude)

    override fun getPosition(): LatLng = latLng

    override fun getTitle(): String = place.name

    override fun getSnippet(): String = place.administrativeDivision ?: place.countryCode

    override fun getZIndex(): Float? = null
}
