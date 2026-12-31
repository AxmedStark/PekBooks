package az.pekstudios.pekbooks.core.model

/** Which book it is: the name of its copy in the app. The same file always has the same id. */
@JvmInline
value class BookId(val key: String)
