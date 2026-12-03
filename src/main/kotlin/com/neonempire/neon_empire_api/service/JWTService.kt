package com.neonempire.neon_empire_api.service

import com.neonempire.neon_empire_api.model.User
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID

@Service
class JWTService (private val jwtEncoder : JwtEncoder,
          @Value("\${JWT_ISSUER}") private val jwtIssuer : String) {

    fun generateToken(userId : UUID, userRole: User.Role, issuedAt: Instant = Instant.now()) : String {

        //creating a claims builder to store jwt claims such as user Id, issuer etc.
        //needed for encoder parameters
        val claimsBuilder = JwtClaimsSet.builder()

        claimsBuilder.subject(userId.toString())

        claimsBuilder.claim("role",userRole.name)

        claimsBuilder.issuer(jwtIssuer)

        claimsBuilder.issuedAt(issuedAt)

        claimsBuilder.expiresAt(issuedAt.plusSeconds(15 * 60))

        val claimsSet = claimsBuilder.build()

        //creating a jws header which is needed for encoder parameters as well
        val jwsBuilder = JwsHeader.with(MacAlgorithm.HS256)

        val jwsHeader = jwsBuilder.build()

        val parameters = JwtEncoderParameters.from(jwsHeader,claimsSet)

        //returning the encoded jwt token as a string
        return jwtEncoder.encode(parameters).tokenValue
    }
}