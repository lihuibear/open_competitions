-- 仅用于初始化空库。
SET NAMES utf8mb4;
CREATE TABLE `User` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nickname` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `passwordHash` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` enum('USER','ADMIN') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'USER',
  `status` enum('NORMAL','MUTED','BANNED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NORMAL',
  `creditScore` int NOT NULL DEFAULT '60',
  `emailVerified` tinyint(1) NOT NULL DEFAULT '0',
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `User_phone_key` (`phone`),
  UNIQUE KEY `User_email_key` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Category` (
  `id` int NOT NULL AUTO_INCREMENT,
  `type` enum('STAGE','SUBJECT','TAG') COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `sort` int NOT NULL DEFAULT '0',
  `visible` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `Category_type_name_key` (`type`,`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Competition` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `abbr` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `organizer` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `url` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `signupUrl` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `level` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `enrollStart` datetime(3) DEFAULT NULL,
  `enrollEnd` datetime(3) DEFAULT NULL,
  `compStart` datetime(3) DEFAULT NULL,
  `compEnd` datetime(3) DEFAULT NULL,
  `fee` int NOT NULL DEFAULT '0',
  `target` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `awards` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `source` enum('ADMIN','USER') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ADMIN',
  `submitterId` int DEFAULT NULL,
  `offline` tinyint(1) NOT NULL DEFAULT '0',
  `views` int NOT NULL DEFAULT '0',
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updatedAt` datetime(3) NOT NULL,
  `edition` int DEFAULT NULL,
  `parentId` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `Competition_url_idx` (`url`),
  KEY `Competition_submitterId_fkey` (`submitterId`),
  KEY `Competition_name_idx` (`name`),
  KEY `Competition_parentId_idx` (`parentId`),
  CONSTRAINT `Competition_parentId_fkey` FOREIGN KEY (`parentId`) REFERENCES `Competition` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `Competition_submitterId_fkey` FOREIGN KEY (`submitterId`) REFERENCES `User` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `CompetitionCategory` (
  `competitionId` int NOT NULL,
  `categoryId` int NOT NULL,
  PRIMARY KEY (`competitionId`,`categoryId`),
  KEY `CompetitionCategory_categoryId_idx` (`categoryId`),
  CONSTRAINT `CompetitionCategory_categoryId_fkey` FOREIGN KEY (`categoryId`) REFERENCES `Category` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `CompetitionCategory_competitionId_fkey` FOREIGN KEY (`competitionId`) REFERENCES `Competition` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `CompetitionVersion` (
  `id` int NOT NULL AUTO_INCREMENT,
  `competitionId` int NOT NULL,
  `field` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `oldValue` text COLLATE utf8mb4_unicode_ci,
  `newValue` text COLLATE utf8mb4_unicode_ci,
  `operatorId` int NOT NULL,
  `fromCorrectionId` int DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `CompetitionVersion_competitionId_fkey` (`competitionId`),
  CONSTRAINT `CompetitionVersion_competitionId_fkey` FOREIGN KEY (`competitionId`) REFERENCES `Competition` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Comment` (
  `id` int NOT NULL AUTO_INCREMENT,
  `competitionId` int NOT NULL,
  `userId` int NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `filteredContent` text COLLATE utf8mb4_unicode_ci,
  `status` enum('APPROVED','PENDING','BLOCKED','FLAGGED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `blockedReason` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reports` int NOT NULL DEFAULT '0',
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `Comment_competitionId_status_idx` (`competitionId`,`status`),
  KEY `Comment_userId_fkey` (`userId`),
  CONSTRAINT `Comment_competitionId_fkey` FOREIGN KEY (`competitionId`) REFERENCES `Competition` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `Comment_userId_fkey` FOREIGN KEY (`userId`) REFERENCES `User` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Correction` (
  `id` int NOT NULL AUTO_INCREMENT,
  `competitionId` int NOT NULL,
  `submitterId` int NOT NULL,
  `field` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `oldValue` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `newValue` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `evidence` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('PENDING','ADOPTED','PARTIALLY_ADOPTED','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `rejectReason` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reviewerId` int DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `Correction_competitionId_fkey` (`competitionId`),
  KEY `Correction_submitterId_fkey` (`submitterId`),
  CONSTRAINT `Correction_competitionId_fkey` FOREIGN KEY (`competitionId`) REFERENCES `Competition` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `Correction_submitterId_fkey` FOREIGN KEY (`submitterId`) REFERENCES `User` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Submission` (
  `id` int NOT NULL AUTO_INCREMENT,
  `submitterId` int NOT NULL,
  `payload` json NOT NULL,
  `dupResult` json DEFAULT NULL,
  `status` enum('PENDING','APPROVED','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `rejectReason` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reviewerId` int DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `Submission_submitterId_fkey` (`submitterId`),
  CONSTRAINT `Submission_submitterId_fkey` FOREIGN KEY (`submitterId`) REFERENCES `User` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Announcement` (
  `id` int NOT NULL AUTO_INCREMENT,
  `title` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `body` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `authorId` int NOT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `AuditLog` (
  `id` int NOT NULL AUTO_INCREMENT,
  `adminId` int NOT NULL,
  `action` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `targetType` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `targetId` int NOT NULL,
  `before` json DEFAULT NULL,
  `after` json DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `DailyStat` (
  `date` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `visits` int NOT NULL DEFAULT '0',
  `registers` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `EmailBlocklist` (
  `id` int NOT NULL AUTO_INCREMENT,
  `domain` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `EmailBlocklist_domain_key` (`domain`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Notification` (
  `id` int NOT NULL AUTO_INCREMENT,
  `userId` int NOT NULL,
  `title` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `body` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `relatedType` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `relatedId` int DEFAULT NULL,
  `isRead` tinyint(1) NOT NULL DEFAULT '0',
  `createdAt` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `SensitiveWord` (
  `id` int NOT NULL AUTO_INCREMENT,
  `word` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `category` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `level` enum('BLOCK','REPLACE','REVIEW') COLLATE utf8mb4_unicode_ci NOT NULL,
  `enabled` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `SensitiveWord_word_key` (`word`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `SystemConfig` (
  `id` int NOT NULL AUTO_INCREMENT,
  `key` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `value` text COLLATE utf8mb4_unicode_ci,
  `updatedAt` datetime(3) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `SystemConfig_key_key` (`key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
