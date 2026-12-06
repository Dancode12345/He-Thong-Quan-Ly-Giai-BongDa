-- Run in SSMS with an administrator login. No DROP and no other database changes.
USE master;
GO
IF DB_ID(N'QL_GIAIBONGDA_KHANHHOA') IS NULL
    CREATE DATABASE [QL_GIAIBONGDA_KHANHHOA];
GO
USE [QL_GIAIBONGDA_KHANHHOA];
GO
