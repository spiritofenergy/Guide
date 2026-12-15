package com.kodex.guide.data.repository

import android.net.Uri
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.google.firebase.Firebase
import com.kodex.guide.data.images.BitmapEncoder
import com.kodex.guide.data.mapper.toBannerDTO
import com.kodex.guide.data.mapper.toBannerEntity
import com.kodex.guide.data.mapper.toBookDTO
import com.kodex.guide.data.mapper.toDTO
import com.kodex.guide.data.mapper.toDomain
import com.kodex.guide.data.mapper.toEntity
import com.kodex.guide.data.mapper.toRatingData
import com.kodex.guide.data.model.RatingDataDTO
import com.kodex.guide.data.source.local.BannerEntity
import com.kodex.guide.data.source.remote.FirebaseBooksDataSource
import com.kodex.guide.di.FirebaseModule
import com.kodex.guide.domain.model.Banner
import com.kodex.guide.domain.model.Book
import com.kodex.guide.domain.model.BookFilterState
import com.kodex.guide.domain.model.RatingData
import com.kodex.guide.domain.repository.BooksRepo
import com.kodex.guide.presentation.home.BookFactoryPaging
import com.kodex.guide.ui.db.RoomDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import com.google.firebase.firestore.Transaction
import com.kodex.guide.data.mapper.toDTO // или где у тебя лежит маппер рейтинга

const val BASE_64 = true

class BooksRepo_Impl @Inject constructor(
    private val dataSource: FirebaseBooksDataSource,
    private val dao: RoomDao,
    private val bitmapEncoder: BitmapEncoder,
    @FirebaseModule.ApplicationScope private val externalScope: CoroutineScope // 👈 Добавили аннотацию
) : BooksRepo {

     init {
        // ✅ Запускаем синхронизацию ОДИН РАЗ при создании репозитория.
        // Она будет идти в фоне, пока UI спокойно читает Room.
        externalScope.launch {
            syncBannersFromFirebase()
        }
    }

    // Поиск в локальной базе (Room)
     suspend fun getBookFromLocal(key: String): Book? {
        return dao.getPostByKey(key)
    }
    // Поиск в Firebase
     suspend fun getBookFromRemote(key: String): Result<Book?> {
        return try {
            val bookDto = dataSource.getBookByKey(key) // Нужно добавить этот метод в FirebaseBooksDataSource
            Result.success(bookDto?.toDomain()) // Конвертация DTO в доменную модель
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    override fun getBooks(
        favsKeysList: List<String>,
        bookFilter: BookFilterState
    ): Flow<PagingData<Book>> {
        return Pager(
            config = PagingConfig(
                pageSize = 16,
                prefetchDistance = 3,
                initialLoadSize = 48,
            ),
            pagingSourceFactory = {
                BookFactoryPaging(
                    dataSource,
                    bookFilter,
                    dao,
                    externalScope = externalScope
                )
            }
        ).flow
    }

    override suspend fun saveBannersToLocalDb(banner: Banner): Result<Unit> {
        return try {
            dao.insertBanners(listOf(banner.toEntity()))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun publishPostAndBanner(book: Book, uri: Uri?): Result<Unit> {
        return try {
            val imageUrl = if (uri != null) bitmapEncoder.imageToBase64(uri) else book.imageUrl
            // ✅ СРАЗУ ставим флаг isBanner = true
            val preparedBook = book.copy(imageUrl = imageUrl, isBanner = true)

            // 1. Сохраняем пост в Firebase
            val postResult = dataSource.saveBook(preparedBook.toBookDTO())
            if (postResult.isFailure) return Result.failure(postResult.exceptionOrNull()!!)

            // 2. Сохраняем баннер в Room
            dao.insertBanner(preparedBook.toBannerEntity())

            // 3. Сохраняем баннер в Firebase (ОДИН РАЗ!)
            val bannerResult = dataSource.saveBannerToFirebase(preparedBook.toBannerDTO())
            if (bannerResult.isFailure) {
                android.util.Log.e("BannerSave", "Ошибка: ${bannerResult.exceptionOrNull()?.message}")
            }

            // ❌ ВСЁ, ЧТО НИЖЕ (второй вызов saveBannerToFirebase), УДАЛИТЬ!
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteBook(book: Book): Result<Unit> {
        return try {
            // ✅ Удаляем из Firebase
            dataSource.deleteBook(book.toBookDTO()).getOrThrow()
            // ✅ Удаляем из Room
            dao.deleteByKey(book.key)
            
            // ✅ Если это баннер — удаляем связанный баннер
            if (book.isBanner) {
                dao.deleteBannerByKey(book.key)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // only BASE64 image
    override suspend fun saveBook(book: Book, uri: Uri?): Result<Unit> {
        val imageUrl = bitmapEncoder.imageToBase64(uri)
        return dataSource.saveBook(book.copy(imageUrl = imageUrl).toBookDTO())
    }

    override suspend fun submitUserRating(ratingData: RatingData, bookId: String): Result<Unit> {
        val result = dataSource.submitUserRating(ratingData.toDTO(), bookId)
        if (result.isSuccess) {
            runCatching {
                dataSource.getBookByKey(bookId)?.toDomain()?.let { updatedBook ->
                    dao.insertPost(updatedBook)
                }
            }
        }
        return result
      //  return dataSource.submitUserRating(ratingData.toDTO(), bookId)
    }
   /* override suspend fun submitUserRating(ratingData: RatingData, bookId: String): Result<Unit> {
        val result = dataSource.submitUserRating(ratingData.toDTO(), bookId)
        if (result.isSuccess) {
            // Подтягиваем обновлённую книгу из Firebase и обновляем Room
            dataSource.getBookByKey(bookId)?.toDomain()?.let { updatedBook ->
                // ВАЖНО: используй тот метод RoomDao, который у тебя уже есть для вставки/обновления поста.
                // Например: dao.insertPost(updatedBook.toEntity()) или dao.upsertPosts(listOf(...))
                dao.insertPost(updatedBook) // <-- проверь точное имя метода в RoomDao
            }
        }
        return result
        // Мы просто конвертируем Domain-модель в DTO и передаем в DataSource.
        // Вся магия с транзакциями теперь живет там.
       // return dataSource.submitUserRating(ratingData.toDTO(), bookId)
    }*/

/*
    override suspend fun submitUserRating(ratingData: RatingData, bookId: String): Result<Unit> {
        return try {
            val db = dataSource.firestore // Берем базу из dataSource
            val bookRef = db.collection("books").document(bookId)

            // ✅ Сохраняем отзыв туда, откуда мы его потом прочитаем (в RATING)
            val ratingRef = db.collection("RATING")
                .document(bookId)
                .collection("RATING_DATA")
                .document(ratingData.uid)

            // 1. Записываем сам отзыв (переводим Domain -> DTO)
            ratingRef.set(ratingData.toDTO()).await()

            // 2. Обновляем статистику книги через транзакцию
            db.runTransaction(Transaction.Function<Unit> { transaction ->
                val snapshot = transaction.get(bookRef)

                val oldSum = snapshot.getDouble("ratingSum") ?: 0.0
                val oldCount = snapshot.getLong("ratingCount")?.toInt() ?: 0

                val newSum = oldSum + (ratingData.rating ?: 0)
                val newCount = oldCount + 1
                val newAvg = if (newCount > 0) newSum / newCount else 0.0

                transaction.update(
                    bookRef,
                    "ratingSum", newSum,
                    "ratingCount", newCount,
                    "averageRating", newAvg
                )
                Unit
            }).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }*/
    override suspend fun reportBook(bookId: String): Result<Unit> {
        return try {
            val bookRef = dataSource.firestore.collection("books").document(bookId)

            dataSource.firestore.runTransaction(Transaction.Function<Unit> { transaction ->
                val snapshot = transaction.get(bookRef)
                val currentReports = snapshot.getLong("reportCount")?.toInt() ?: 0
                val newReports = currentReports + 1

                if (newReports >= 10) {
                    // Если 10 жалоб - удаляем книгу (или скрываем, меняя флаг isActive = false)
                    transaction.delete(bookRef)
                } else {
                    // Иначе просто увеличиваем счетчик
                    transaction.update(bookRef, "reportCount", newReports)
                }
                Unit
            }).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }

    }
    /* override suspend fun submitUserRating(ratingData: RatingData, bookId: String): Result<Unit> {
         return try {
             val bookRef = dataSource.firestore.collection("books").document(bookId)

             // 1. Сохраняем сам отзыв в подколлекцию
             bookRef.collection("ratings").document(ratingData.uid).set(ratingData).await()

             // 2. Обновляем книгу через транзакцию
             dataSource.firestore.runTransaction(Transaction.Function<Unit> { transaction ->
                 val snapshot = transaction.get(bookRef)

                 // Получаем старые значения (если пусто, то 0)
                 val oldSum = snapshot.getDouble("ratingSum") ?: 0.0
                 val oldCount = snapshot.getLong("ratingCount")?.toInt() ?: 0

                 // Считаем новую сумму и количество
                 val newSum = oldSum + (ratingData.rating?: 0)
                 val newCount = oldCount + 1

                 // Считаем новый средний балл
                 val newAvg = newSum / newCount

                 // Записываем всё обратно
                 transaction.update(
                     bookRef,
                     "ratingSum", newSum,
                     "ratingCount", newCount,
                     "averageRating", newAvg
                 )
                 Unit
             }).await()

             Result.success(Unit)
         } catch (e: Exception) {
             Result.failure(e)
         }
     }*/
   /* override suspend fun submitUserRating(
        ratingData: RatingData,
        bookId: String
    ): Result<Unit> {
        return dataSource.submitUserRating(ratingData.toDTO(), bookId)
    }*/

    /*override suspend fun deleteComment(uid: String): Result<Unit> {
        return dataSource.deleteComment(uid)
    }*/

    /* override fun getBannersFlow(): Flow<List<Banner>> {
        return dao.getAllActiveBannersFlow().map { entities ->
            entities.map { it.toDomain() } // Конвертируем Entity в чистую модель Banner
        }
    }*/
    // В BooksRepo_Impl.kt
    override fun getBannersFlow(): Flow<List<Banner>> {
        return dao.getAllActiveBannersFlow()
            .map { entities -> entities.map { it.toDomain() } }
    }

    private suspend fun syncBannersFromFirebase() {
        dataSource.deleteExpiredBanners()
        val result = dataSource.getActiveBannersFromFirebase()
        if (result.isSuccess) {
            val remoteBanners = result.getOrNull() ?: return
            val entities: List<BannerEntity> = remoteBanners.map { dto ->
                dto.toEntity()
            }
            // 3. Обновляем Room одной транзакцией (без моргания)
            dao.replaceAllBanners(entities)
            //  dao.insertBanners(entities)  // ← Просто entities, без listOf()
        }
    }
    /*
        private suspend fun syncBannersFromFirebase() {
            // 1. Сначала удаляем просроченные баннеры прямо из Firebase
            dataSource.deleteExpiredBanners()
            val result = dataSource.getActiveBannersFromFirebase()
            if (result.isSuccess) {
                val remoteBanners = result.getOrNull()
                if (remoteBanners != null) {
                    Log.d("BannerSync", "✅ Получено ${remoteBanners.size} баннеров из Firebase")
                    // 1. Очищаем старые баннеры
                    dao.deleteAllBanners()
                    // 3. Конвертируем BookDTO в BannerEntity с помощью НОВОГО маппера
                    val entities: List<BannerEntity> = remoteBanners.map { dto ->
                        dto.toBannerEntity() }
                    // 3. Сохраняем ВЕСЬ СПИСОК ОДНИМ ВЫЗОВОМ
                    dao.insertBanners(entities)  // ← Просто entities, без listOf()
                    Log.d("BannerSync", "💾 Успешно сохранено ${entities.size} баннеров в Room")
                }
            }
        }*/

    override suspend fun getBookComments(bookId: String): Result<List<RatingData>> {
        return dataSource.getBookComments(bookId).map { list ->
            list.map { rData ->
                rData.toRatingData()
            }
        }
    }

    override suspend fun getUserRating(bookId: String): Result<RatingData?> {
        return dataSource.getUserRating(bookId).map {
            it?.toRatingData()
        }
    }
}