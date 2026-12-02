/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * GetContributorsUseCase.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.domain.use_case.get_contributors

import com.sandip.presly.domain.model.Contributor
import com.sandip.presly.domain.model.Resource
import com.sandip.presly.domain.repository.PreslyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import javax.inject.Inject

class GetContributorsUseCase @Inject constructor(
    private val preslyRepository: PreslyRepository
) {
    operator fun invoke(): Flow<Resource<List<Contributor>>> = flow {
        try {
            emit(Resource.Loading())
            val contributors = preslyRepository.getContributors()
            emit(Resource.Success(contributors))
        } catch (e: IOException) {
            emit(Resource.Error("Couldn't reach server. Check your internet connection."))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unexpected error occurred"))
        }
    }
}