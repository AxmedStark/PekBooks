package az.pekstudios.pekbooks.core.model

/** A book in the folder of the user that was not opened yet, so only the name of its file is known. */
data class FolderBook(
    /** Opens the file, as long as the folder is chosen. */
    val address: String,
    val title: String,
)
