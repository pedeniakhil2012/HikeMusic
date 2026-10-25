package com.hikemusic.app.data.tidb

object TiDBConfig {
    const val HOST = "gateway01.ap-southeast-1.prod.alicloud.tidbcloud.com"
    const val PORT = 4000
    const val USERNAME = "2cJCye3Kvbi4JRY.root"
    const val PASSWORD = "DBqcryTswVEbH9uE"
    const val DATABASE = "hikemusic"

    val JDBC_URL: String
        get() = "jdbc:mariadb://$HOST:$PORT/$DATABASE?useSsl=true&trustServerCertificate=true&disableSslHostnameVerification=true&tlsSocketType=ANDROID&connectTimeout=10000&socketTimeout=15000&characterEncoding=utf8"
}
