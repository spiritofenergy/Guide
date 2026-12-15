package com.kodex.guide.data.source.remote

 import android.util.Log
 import androidx.annotation.OptIn
 import com.google.firebase.Firebase
 import com.google.firebase.auth.FirebaseAuth
 import com.google.firebase.firestore.FirebaseFirestore
 import com.google.firebase.firestore.Query
 import com.google.firebase.firestore.Transaction
 import com.google.firebase.firestore.firestore
 import com.kodex.guide.data.mapper.toFirebaseFields
 import com.kodex.guide.data.model.BannerDTO
 import com.kodex.guide.data.model.BookDTO
 import com.kodex.guide.data.model.BooksPageDTO
 import com.kodex.guide.data.model.RatingDataDTO
 import com.kodex.guide.data.source.remote.FirebaseConst.BANNERS
 import com.kodex.guide.domain.model.BookCategories
 import com.kodex.guide.data.source.remote.FirebaseConst.CATEGORY_INDEX
 import com.kodex.guide.data.source.remote.FirebaseConst.KEY
 import com.kodex.guide.data.source.remote.FirebaseConst.MODERATION
 import com.kodex.guide.data.source.remote.FirebaseConst.POSTS
 import com.kodex.guide.data.source.remote.FirebaseConst.RATING
 import com.kodex.guide.data.source.remote.FirebaseConst.RATING_DATA
 import com.kodex.guide.data.source.remote.FirebaseConst.SEARCH_TITLE
 import com.kodex.guide.domain.model.BookFilterState
 import kotlinx.coroutines.tasks.await
 import javax.inject.Singleton

@Singleton
class FirebaseBooksDataSource(
    private val fireStore: FirebaseFirestore,
    private val auth: FirebaseAuth,

    ) {
    val firestore = Firebase.firestore
    suspend fun getActiveBannersFromFirebase(): Result<List<BannerDTO>> {
        return try {
            val querySnapshot = fireStore.collection(BANNERS).get().await()
            val banners = querySnapshot.toObjects(BannerDTO::class.java)
            Result.success(banners)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Новый метод для удаления просроченных баннеров из Firebase
    suspend fun deleteExpiredBanners() {
        try {
            val now = System.currentTimeMillis()
            // Ищем баннеры, у которых expireDate меньше текущего времени и он не равен 0
            val querySnapshot = fireStore.collection("banners")
                .whereLessThan("bannerExpireDate", now)
                .get()
                .await()

            for (doc in querySnapshot.documents) {
                // Удаляем просроченные документы
                doc.reference.delete().await()
            }
        } catch (e: Exception) {
            Log.e("FirebaseBooksDataSource", "Ошибка при удалении просроченных")
        }
    }
    suspend fun getBookByKey(key: String): BookDTO? {
        return try {
            val doc = fireStore.collection(POSTS).document(key).get().await()
            doc.toObject(BookDTO::class.java)
        } catch (e: Exception) {
            null
        }
    }
    suspend fun nextPage(
        pageSize: Long,
        currentKey: String?,
        bookFilter: BookFilterState,
    ): BooksPageDTO{
        var query: Query = fireStore.collection(POSTS)
            .limit(pageSize)
            .orderBy(bookFilter.filterData.filterType.toFirebaseFields())

        query = when (bookFilter.category) {
            BookCategories.ALL -> query
            else -> query.whereEqualTo(CATEGORY_INDEX, bookFilter.category.id)
        }

        if (bookFilter.searchText.isNotEmpty()) {
            query = query.whereGreaterThanOrEqualTo(SEARCH_TITLE, bookFilter.searchText.lowercase())
                .whereLessThan(SEARCH_TITLE, "${bookFilter.searchText.lowercase()}\uF7FF")
        }

      /*  if (bookFilter.searchText.isNotEmpty()) {
            query = query.whereGreaterThanOrEqualTo(SEARCH_TITLE, bookFilter.searchText)
                .whereLessThan(SEARCH_TITLE, "${bookFilter.searchText}\uF7FF")
        }*/

        if (bookFilter.filterData.filterType.toFirebaseFields() == FirebaseConst.PRICE
            && bookFilter.filterData.minPrise != 0
            && bookFilter.filterData.maxPrise != 0
            && bookFilter.filterData.minPrise <= bookFilter.filterData.minPrise
            ) {
            query = query.whereGreaterThanOrEqualTo(FirebaseConst.PRICE, bookFilter.filterData.minPrise)
                .whereLessThanOrEqualTo(FirebaseConst.PRICE, bookFilter.filterData.maxPrise)
        }

        if (currentKey != null) {
            query = query.startAfter(currentKey)
        }
        val querySnapshot = query.get().await()
        val books = querySnapshot.toObjects(BookDTO::class.java)
        val updatedBooks = books


        return BooksPageDTO(updatedBooks, books.lastOrNull()?.title)
    }

    suspend fun saveBook(book: BookDTO): Result<Unit> {
       return try {
           val db = fireStore.collection(POSTS)
           val key = if (book.key.isEmpty()) db.document().id else book.key
           db.document(key)
               .set(
                   book.copy(key = key)).await()
           Result.success(Unit)
       }catch (e: Exception){
           Result.failure(e)
       }
   }
    suspend fun saveBannerToFirebase(banner: BannerDTO): Result<Unit> {
        return try {
            val db = fireStore.collection(BANNERS) // Отдельная коллекция
            val key = if (banner.key.isEmpty()) db.document().id else banner.key
            db.document(key).set(banner.copy(key = key)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    suspend fun submitUserRating(ratingData: RatingDataDTO, bookId: String): Result<Unit> {
        return try {
            val bookRef = fireStore.collection(POSTS).document(bookId)
            val ratingRef = fireStore.collection(RATING)
                .document(bookId)
                .collection(RATING_DATA)
                .document(ratingData.uid)

            // Используем транзакцию, чтобы атомарно обновить и отзыв, и среднее
            fireStore.runTransaction(Transaction.Function<Unit> { transaction ->
                val bookSnapshot = transaction.get(bookRef)
                val ratingSnapshot = transaction.get(ratingRef)

                // Получаем текущие цифры книги
                val oldAvg = bookSnapshot.getDouble("averageRating") ?: 0.0
                val oldCount = bookSnapshot.getLong("ratingCount")?.toInt() ?: 0

                // Узнаем, ставил ли этот юзер уже оценку
                val isUpdating = ratingSnapshot.exists()
                val oldUserRating = ratingSnapshot.getLong("rating")?.toDouble() ?: 0.0

                var newCount = oldCount
                var newSum = oldAvg * oldCount // Восстанавливаем сумму из среднего

                if (isUpdating) {
                    // Если меняет оценку: вычитаем старую, прибавляем новую. Кол-во не меняется.
                    newSum = newSum - oldUserRating + (ratingData.rating ?: 0)
                } else {
                    // Если ставит впервые: прибавляем оценку, кол-во + 1.
                    newCount += 1
                    newSum += (ratingData.rating ?: 0)
                }

                val newAvg = if (newCount > 0) newSum / newCount else 0.0

                // 1. Сохраняем сам отзыв
                transaction.set(ratingRef, ratingData)

                // 2. Обновляем цифры в книге
                transaction.update(bookRef, mapOf(
                    "averageRating" to newAvg,
                    "ratingCount" to newCount
                ))
                Unit
            }).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
  /*  suspend fun submitUserRating(ratingData: RatingDataDTO, bookId: String): Result<Unit> {
        if (auth.uid == null) return Result.failure(Throwable("User not authenticated"))
      return  try {
            fireStore.collection(MODERATION)
                .document(auth.uid!!)
                .set(ratingData.copy(
                    name = auth.currentUser?.email ?: "Unknown",
                    uid = auth.uid!!,
                    bookId = bookId
                )).await()
            Result.success(Unit)
        }catch (e: Exception){
            Result.failure(e)
        }
    }*/
    suspend fun deleteComment(uid: String): Result<Unit> {
       return try {
           fireStore.collection(MODERATION)
               .document(uid)
               .delete().await()
           Result.success(Unit)
       }catch (e: Exception){
           Result.failure(e)
       }
    }

    suspend fun getBookComments(bookId: String): Result<List<RatingDataDTO>> {
       return try {
           val querySnapshot = fireStore.collection(RATING)
               .document(bookId)
               .collection(RATING_DATA)
               .get().await()
           Result.success(querySnapshot.toObjects(RatingDataDTO::class.java))
       }catch (e: Exception){
           Result.failure(e)
       }
    }
    suspend fun getUserRating(bookId: String): Result<RatingDataDTO?> {
        if (auth.uid == null) return  Result.failure(Throwable("User not authenticated"))
       return try {
            val querySnapshot = fireStore.collection(RATING)
                .document(bookId)
                .collection(RATING_DATA)
                .document(auth.uid!!)
                .get().await()
            return  Result.success(querySnapshot.toObject(RatingDataDTO::class.java))
      }  catch (e:Exception){
            Result.failure(e)
        }
    }


    suspend fun deleteBook(book: BookDTO): Result<Unit> {
        return try {
            fireStore.collection(POSTS)
                .document(book.key)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}