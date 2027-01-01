-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Jan 01, 2027 at 01:00 PM
-- Server version: 10.11.16-MariaDB
-- PHP Version: 8.5.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `pos_db`
--

-- --------------------------------------------------------

--
-- Table structure for table `bills`
--

CREATE TABLE `bills` (
  `bill_id` int(11) NOT NULL,
  `bill_no` varchar(30) NOT NULL,
  `bill_date` date NOT NULL,
  `bill_time` time NOT NULL,
  `customer_phone` varchar(20) DEFAULT NULL,
  `customer_address` varchar(255) DEFAULT NULL,
  `total_discount` decimal(10,2) NOT NULL DEFAULT 0.00,
  `total_price` decimal(10,2) NOT NULL DEFAULT 0.00,
  `amount_paid` decimal(10,2) NOT NULL DEFAULT 0.00,
  `balance_amount` decimal(10,2) NOT NULL DEFAULT 0.00
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `bills`
--

INSERT INTO `bills` (`bill_id`, `bill_no`, `bill_date`, `bill_time`, `customer_phone`, `customer_address`, `total_discount`, `total_price`, `amount_paid`, `balance_amount`) VALUES
(1, 'BILL-0001', '2026-12-28', '14:35:20', '0771234567', 'No. 45, Galle Road, Colombo 03', 8.50, 2601.50, 3000.00, 398.50),
(2, 'BILL-0002', '2026-12-30', '09:15:45', '0719876543', '12/B Temple Lane, Kandy', 82.50, 2437.50, 2500.00, 62.50),
(3, 'BILL-0003', '2027-01-01', '11:05:10', NULL, NULL, 0.00, 1710.00, 2000.00, 290.00);

-- --------------------------------------------------------

--
-- Table structure for table `bill_items`
--

CREATE TABLE `bill_items` (
  `bill_item_id` int(11) NOT NULL,
  `bill_id` int(11) NOT NULL,
  `item_name` varchar(150) NOT NULL,
  `item_qty` decimal(10,2) NOT NULL,
  `unit_price` decimal(10,2) NOT NULL,
  `discount_amount` decimal(10,2) NOT NULL DEFAULT 0.00,
  `line_total` decimal(10,2) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `bill_items`
--

INSERT INTO `bill_items` (`bill_item_id`, `bill_id`, `item_name`, `item_qty`, `unit_price`, `discount_amount`, `line_total`) VALUES
(1, 1, 'Full Cream Milk Powder 400g', 2.00, 1080.00, 0.00, 2160.00),
(2, 1, 'Red Lentils Mysore Dhal (Loose)', 5.00, 34.00, 8.50, 161.50),
(3, 1, 'White Sandwich Bread Loaf', 1.00, 280.00, 0.00, 280.00),
(4, 2, 'Ceylon Black Tea 200g', 2.00, 680.00, 0.00, 1360.00),
(5, 2, 'Tomatoes', 10.00, 30.00, 30.00, 270.00),
(6, 2, 'Mineral Water Bottle 1.5L', 3.00, 170.00, 0.00, 510.00),
(7, 2, 'Hand Sanitizer Gel 100ml', 1.00, 350.00, 52.50, 297.50),
(11, 3, 'Cream Cracker Biscuits 190g', 3.00, 290.00, 0.00, 870.00),
(12, 3, 'Ginger Beer 1.5L', 2.00, 420.00, 0.00, 840.00);

-- --------------------------------------------------------

--
-- Table structure for table `items`
--

CREATE TABLE `items` (
  `item_id` int(11) NOT NULL,
  `barcode` varchar(50) DEFAULT NULL,
  `item_name` varchar(150) NOT NULL,
  `unit_type` enum('UNIT','G','ML') NOT NULL DEFAULT 'UNIT',
  `base_qty` int(11) NOT NULL DEFAULT 1,
  `unit_price` decimal(10,2) NOT NULL,
  `cost_price` decimal(10,2) NOT NULL DEFAULT 0.00,
  `discount_percent` decimal(5,2) NOT NULL DEFAULT 0.00,
  `stock_qty` decimal(10,2) NOT NULL DEFAULT 0.00,
  `status` enum('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  `created_at` timestamp NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `items`
--

INSERT INTO `items` (`item_id`, `barcode`, `item_name`, `unit_type`, `base_qty`, `unit_price`, `cost_price`, `discount_percent`, `stock_qty`, `status`, `created_at`) VALUES
(1, NULL, 'Red Kekulu Rice (Loose)', 'G', 100, 22.00, 18.50, 0.00, 50000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(2, NULL, 'White Samba Rice (Loose)', 'G', 100, 24.00, 20.00, 0.00, 45000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(3, NULL, 'Keeri Samba Rice (Loose)', 'G', 100, 32.00, 27.50, 0.00, 30000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(4, NULL, 'Red Lentils Mysore Dhal (Loose)', 'G', 100, 34.00, 28.00, 5.00, 25000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(5, NULL, 'Green Gram Mung Beans (Loose)', 'G', 100, 85.00, 72.00, 0.00, 15000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(6, NULL, 'Chickpeas Kadala (Loose)', 'G', 100, 62.00, 53.00, 0.00, 18000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(7, NULL, 'White Sugar (Loose)', 'G', 100, 26.00, 22.00, 0.00, 40000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(8, NULL, 'Brown Sugar (Loose)', 'G', 100, 36.00, 30.50, 0.00, 20000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(9, NULL, 'Wheat Flour (Loose)', 'G', 100, 21.00, 17.50, 0.00, 35000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(10, '2000000000010', 'Basmati Rice (Loose)', 'G', 100, 55.00, 46.00, 0.00, 12000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(11, NULL, 'Big Onions', 'G', 100, 28.00, 21.00, 0.00, 22000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(12, NULL, 'Red Onions', 'G', 100, 42.00, 34.00, 0.00, 10000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(13, NULL, 'Potatoes (Local)', 'G', 100, 38.00, 30.00, 0.00, 25000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(14, NULL, 'Carrots', 'G', 100, 35.00, 26.00, 0.00, 12000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(15, NULL, 'Tomatoes', 'G', 100, 30.00, 22.00, 10.00, 9000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(16, NULL, 'Green Beans', 'G', 100, 45.00, 35.00, 0.00, 8000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(17, NULL, 'Garlic', 'G', 100, 68.00, 55.00, 0.00, 6000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(18, NULL, 'Fresh Ginger', 'G', 100, 95.00, 78.00, 0.00, 4000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(19, NULL, 'Ambul Banana', 'G', 100, 24.00, 18.00, 0.00, 14000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(20, NULL, 'Red Papaya', 'G', 100, 26.00, 19.00, 0.00, 11000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(21, '4791000000211', 'Chili Powder (Loose)', 'G', 100, 145.00, 118.00, 0.00, 5000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(22, '4791000000228', 'Roasted Curry Powder (Loose)', 'G', 100, 160.00, 130.00, 0.00, 4500.00, 'ACTIVE', '2026-12-01 11:33:08'),
(23, '4791000000235', 'Turmeric Powder (Loose)', 'G', 100, 190.00, 155.00, 0.00, 3000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(24, '4791000000242', 'Black Peppercorns (Loose)', 'G', 100, 280.00, 230.00, 0.00, 2500.00, 'ACTIVE', '2026-12-01 11:33:08'),
(25, '4791000000259', 'Cinnamon Sticks (Loose)', 'G', 100, 350.00, 290.00, 5.00, 2000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(26, NULL, 'Pure Coconut Oil (Loose)', 'ML', 100, 88.00, 74.00, 0.00, 25000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(27, NULL, 'Vegetable Cooking Oil (Loose)', 'ML', 100, 72.00, 60.00, 0.00, 20000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(28, NULL, 'Fresh Cow Milk (Loose)', 'ML', 100, 38.00, 30.00, 0.00, 15000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(29, NULL, 'Kithul Treacle (Loose)', 'ML', 100, 210.00, 175.00, 0.00, 5000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(30, NULL, 'Pure Bees Honey (Loose)', 'ML', 100, 320.00, 265.00, 0.00, 3500.00, 'ACTIVE', '2026-12-01 11:33:08'),
(31, '0479100000310', 'Full Cream Milk Powder 400g', 'UNIT', 1, 1080.00, 960.00, 0.00, 60.00, 'ACTIVE', '2026-12-01 11:33:08'),
(32, '0479100000327', 'Full Cream Milk Powder 1kg', 'UNIT', 1, 2650.00, 2380.00, 5.00, 35.00, 'ACTIVE', '2026-12-01 11:33:08'),
(33, '4791000000334', 'Fresh Milk Carton 1L', 'UNIT', 1, 460.00, 395.00, 0.00, 48.00, 'ACTIVE', '2026-12-01 11:33:08'),
(34, '4791000000341', 'Vanilla Flavoured Milk 180ml', 'UNIT', 1, 130.00, 105.00, 0.00, 90.00, 'ACTIVE', '2026-12-01 11:33:08'),
(35, '4791000000358', 'Chocolate Flavoured Milk 180ml', 'UNIT', 1, 130.00, 105.00, 0.00, 85.00, 'ACTIVE', '2026-12-01 11:33:08'),
(36, '4791000000365', 'Set Yoghurt 80g', 'UNIT', 1, 80.00, 65.00, 0.00, 120.00, 'ACTIVE', '2026-12-01 11:33:08'),
(37, '4791000000372', 'Salted Butter 200g', 'UNIT', 1, 1150.00, 990.00, 0.00, 40.00, 'ACTIVE', '2026-12-01 11:33:08'),
(38, '4791000000389', 'Margarine Tub 250g', 'UNIT', 1, 640.00, 540.00, 0.00, 55.00, 'ACTIVE', '2026-12-01 11:33:08'),
(39, '4791000000396', 'Cheddar Cheese Wedges 120g', 'UNIT', 1, 820.00, 700.00, 10.00, 30.00, 'ACTIVE', '2026-12-01 11:33:08'),
(40, '4791000000402', 'Farm Eggs Pack of 10', 'UNIT', 1, 490.00, 420.00, 0.00, 45.00, 'ACTIVE', '2026-12-01 11:33:08'),
(41, '4791000000419', 'White Sandwich Bread Loaf', 'UNIT', 1, 280.00, 230.00, 0.00, 30.00, 'ACTIVE', '2026-12-01 11:33:08'),
(42, '4791000000426', 'Wholemeal Brown Bread Loaf', 'UNIT', 1, 340.00, 280.00, 0.00, 20.00, 'ACTIVE', '2026-12-01 11:33:08'),
(43, '4791000000433', 'Burger Buns Pack of 4', 'UNIT', 1, 240.00, 195.00, 0.00, 25.00, 'ACTIVE', '2026-12-01 11:33:08'),
(44, '4791000000440', 'Rolled Oats 500g', 'UNIT', 1, 780.00, 660.00, 5.00, 35.00, 'ACTIVE', '2026-12-01 11:33:08'),
(45, '4791000000457', 'Corn Flakes Cereal 250g', 'UNIT', 1, 890.00, 750.00, 0.00, 28.00, 'ACTIVE', '2026-12-01 11:33:08'),
(46, '4791000000464', 'Mixed Fruit Jam 300g', 'UNIT', 1, 560.00, 470.00, 0.00, 40.00, 'ACTIVE', '2026-12-01 11:33:08'),
(47, '4791000000471', 'Strawberry Jam 300g', 'UNIT', 1, 620.00, 520.00, 0.00, 32.00, 'ACTIVE', '2026-12-01 11:33:08'),
(48, '4791000000488', 'Smooth Peanut Butter 340g', 'UNIT', 1, 980.00, 830.00, 0.00, 24.00, 'ACTIVE', '2026-12-01 11:33:08'),
(49, '4791000000495', 'Chocolate Spread Jar 350g', 'UNIT', 1, 1450.00, 1220.00, 10.00, 18.00, 'ACTIVE', '2026-12-01 11:33:08'),
(50, '4791000000501', 'Plain Sponge Cake 300g', 'UNIT', 1, 520.00, 430.00, 0.00, 15.00, 'ACTIVE', '2026-12-01 11:33:08'),
(51, '4791000000518', 'Ceylon Black Tea 200g', 'UNIT', 1, 680.00, 570.00, 0.00, 70.00, 'ACTIVE', '2026-12-01 11:33:08'),
(52, '4791000000525', 'Green Tea Bags 25 Pack', 'UNIT', 1, 540.00, 450.00, 0.00, 45.00, 'ACTIVE', '2026-12-01 11:33:08'),
(53, '4791000000532', 'Instant Coffee Jar 50g', 'UNIT', 1, 920.00, 790.00, 5.00, 50.00, 'ACTIVE', '2026-12-01 11:33:08'),
(54, '4791000000549', 'Malt Chocolate Drink 400g', 'UNIT', 1, 1120.00, 960.00, 0.00, 42.00, 'ACTIVE', '2026-12-01 11:33:08'),
(55, '4791000000556', 'Mineral Water Bottle 500ml', 'UNIT', 1, 100.00, 75.00, 0.00, 200.00, 'ACTIVE', '2026-12-01 11:33:08'),
(56, '4791000000563', 'Mineral Water Bottle 1.5L', 'UNIT', 1, 170.00, 130.00, 0.00, 140.00, 'ACTIVE', '2026-12-01 11:33:08'),
(57, '4791000000570', 'Ginger Beer 1.5L', 'UNIT', 1, 420.00, 350.00, 0.00, 65.00, 'ACTIVE', '2026-12-01 11:33:08'),
(58, '4791000000587', 'Cream Soda 1.5L', 'UNIT', 1, 420.00, 350.00, 0.00, 60.00, 'ACTIVE', '2026-12-01 11:33:08'),
(59, '4791000000594', 'Cola Soft Drink 500ml', 'UNIT', 1, 200.00, 165.00, 0.00, 95.00, 'ACTIVE', '2026-12-01 11:33:08'),
(60, '4791000000600', 'Mango Nectar Juice 1L', 'UNIT', 1, 550.00, 460.00, 10.00, 38.00, 'ACTIVE', '2026-12-01 11:33:08'),
(61, '4791000000617', 'Cream Cracker Biscuits 190g', 'UNIT', 1, 290.00, 240.00, 0.00, 80.00, 'ACTIVE', '2026-12-01 11:33:08'),
(62, '4791000000624', 'Marie Biscuits 160g', 'UNIT', 1, 220.00, 180.00, 0.00, 90.00, 'ACTIVE', '2026-12-01 11:33:08'),
(63, '4791000000631', 'Chocolate Cream Biscuits 100g', 'UNIT', 1, 180.00, 145.00, 0.00, 110.00, 'ACTIVE', '2026-12-01 11:33:08'),
(64, '4791000000648', 'Ginger Biscuits 100g', 'UNIT', 1, 190.00, 155.00, 0.00, 75.00, 'ACTIVE', '2026-12-01 11:33:08'),
(65, '4791000000655', 'Salted Potato Chips 60g', 'UNIT', 1, 260.00, 210.00, 0.00, 65.00, 'ACTIVE', '2026-12-01 11:33:08'),
(66, '4791000000662', 'Spicy Cassava Chips 75g', 'UNIT', 1, 190.00, 150.00, 0.00, 70.00, 'ACTIVE', '2026-12-01 11:33:08'),
(67, '4791000000679', 'Milk Chocolate Bar 50g', 'UNIT', 1, 320.00, 265.00, 5.00, 85.00, 'ACTIVE', '2026-12-01 11:33:08'),
(68, '4791000000686', 'Roasted Peanuts Salted 100g', 'UNIT', 1, 240.00, 195.00, 0.00, 55.00, 'ACTIVE', '2026-12-01 11:33:08'),
(69, '4791000000693', 'Cashew Nuts Roasted 100g', 'UNIT', 1, 850.00, 720.00, 0.00, 25.00, 'ACTIVE', '2026-12-01 11:33:08'),
(70, '4791000000709', 'Cheese Crackers 120g', 'UNIT', 1, 250.00, 205.00, 0.00, 0.00, 'ACTIVE', '2026-12-01 11:33:08'),
(71, '4791000000716', 'Instant Noodles Chicken 75g', 'UNIT', 1, 135.00, 110.00, 0.00, 150.00, 'ACTIVE', '2026-12-01 11:33:08'),
(72, '4791000000723', 'Instant Noodles Curry 75g', 'UNIT', 1, 135.00, 110.00, 0.00, 140.00, 'ACTIVE', '2026-12-01 11:33:08'),
(73, '4791000000730', 'Spaghetti Pasta 400g', 'UNIT', 1, 480.00, 400.00, 0.00, 50.00, 'ACTIVE', '2026-12-01 11:33:08'),
(74, '4791000000747', 'Tomato Ketchup 400g', 'UNIT', 1, 460.00, 385.00, 0.00, 45.00, 'ACTIVE', '2026-12-01 11:33:08'),
(75, '4791000000754', 'Sweet Chili Sauce 350g', 'UNIT', 1, 490.00, 410.00, 0.00, 38.00, 'ACTIVE', '2026-12-01 11:33:08'),
(76, '4791000000761', 'Dark Soy Sauce 350ml', 'UNIT', 1, 390.00, 325.00, 0.00, 40.00, 'ACTIVE', '2026-12-01 11:33:08'),
(77, '4791000000778', 'Canned Mackerel Fish 425g', 'UNIT', 1, 690.00, 590.00, 5.00, 60.00, 'ACTIVE', '2026-12-01 11:33:08'),
(78, '4791000000785', 'Coconut Milk Powder 150g', 'UNIT', 1, 430.00, 360.00, 0.00, 65.00, 'ACTIVE', '2026-12-01 11:33:08'),
(79, '4791000000792', 'Table Salt Packet 400g', 'UNIT', 1, 120.00, 95.00, 0.00, 100.00, 'ACTIVE', '2026-12-01 11:33:08'),
(80, '4791000000808', 'Vegetable Stock Cubes 6 Pack', 'UNIT', 1, 210.00, 170.00, 0.00, 75.00, 'ACTIVE', '2026-12-01 11:33:08'),
(81, '4791000000815', 'Herbal Bath Soap 100g', 'UNIT', 1, 165.00, 135.00, 0.00, 120.00, 'ACTIVE', '2026-12-01 11:33:08'),
(82, '4791000000822', 'Baby Soap 75g', 'UNIT', 1, 195.00, 160.00, 0.00, 80.00, 'ACTIVE', '2026-12-01 11:33:08'),
(83, '4791000000839', 'Mint Toothpaste 120g', 'UNIT', 1, 360.00, 300.00, 0.00, 70.00, 'ACTIVE', '2026-12-01 11:33:08'),
(84, '4791000000846', 'Soft Bristle Toothbrush', 'UNIT', 1, 180.00, 140.00, 0.00, 90.00, 'ACTIVE', '2026-12-01 11:33:08'),
(85, '4791000000853', 'Anti-Dandruff Shampoo 180ml', 'UNIT', 1, 790.00, 660.00, 10.00, 40.00, 'ACTIVE', '2026-12-01 11:33:08'),
(86, '4791000000860', 'Moisturizing Body Wash 250ml', 'UNIT', 1, 890.00, 740.00, 0.00, 35.00, 'ACTIVE', '2026-12-01 11:33:08'),
(87, '4791000000877', 'Hand Sanitizer Gel 100ml', 'UNIT', 1, 350.00, 280.00, 15.00, 50.00, 'ACTIVE', '2026-12-01 11:33:08'),
(88, '4791000000884', 'Roll-On Deodorant 50ml', 'UNIT', 1, 740.00, 615.00, 0.00, 45.00, 'ACTIVE', '2026-12-01 11:33:08'),
(89, '4791000000891', 'Aloe Vera Body Lotion 200ml', 'UNIT', 1, 860.00, 710.00, 0.00, 30.00, 'ACTIVE', '2026-12-01 11:33:08'),
(90, '4791000000907', 'Facial Tissue Box 100 Sheets', 'UNIT', 1, 310.00, 250.00, 0.00, 60.00, 'ACTIVE', '2026-12-01 11:33:08'),
(91, '4791000000914', 'Washing Powder 1kg', 'UNIT', 1, 620.00, 520.00, 5.00, 55.00, 'ACTIVE', '2026-12-01 11:33:08'),
(92, '4791000000921', 'Dishwash Liquid Lemon 500ml', 'UNIT', 1, 410.00, 340.00, 0.00, 65.00, 'ACTIVE', '2026-12-01 11:33:08'),
(93, '4791000000938', 'Pine Floor Cleaner 1L', 'UNIT', 1, 580.00, 480.00, 0.00, 40.00, 'ACTIVE', '2026-12-01 11:33:08'),
(94, '4791000000945', 'Toilet Bowl Cleaner 500ml', 'UNIT', 1, 470.00, 390.00, 0.00, 45.00, 'ACTIVE', '2026-12-01 11:33:08'),
(95, NULL, 'Liquid Laundry Detergent (Refill)', 'ML', 100, 65.00, 52.00, 0.00, 20000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(96, NULL, 'Dishwash Liquid (Refill)', 'ML', 100, 55.00, 44.00, 0.00, 18000.00, 'ACTIVE', '2026-12-01 11:33:08'),
(97, '4791000000976', 'Kitchen Paper Towel 2-Roll', 'UNIT', 1, 590.00, 490.00, 0.00, 35.00, 'ACTIVE', '2026-12-01 11:33:08'),
(98, '4791000000983', 'Discontinued Mint Candy Pack', 'UNIT', 1, 150.00, 120.00, 0.00, 0.00, 'INACTIVE', '2026-12-01 11:33:08'),
(99, '4791000000990', 'Old Promo Soda 1L (Discontinued)', 'UNIT', 1, 300.00, 240.00, 0.00, 10.00, 'INACTIVE', '2026-12-01 11:33:08'),
(100, '0001234567895', 'Test Leading-Zero Item (Inactive)', 'UNIT', 1, 250.00, 200.00, 0.00, 5.00, 'INACTIVE', '2026-12-01 11:33:08');

-- --------------------------------------------------------

--
-- Table structure for table `user`
--

CREATE TABLE `user` (
  `user_id` int(11) NOT NULL,
  `username` varchar(255) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `user`
--

INSERT INTO `user` (`user_id`, `username`, `password_hash`, `role`) VALUES
(1, 'Kamal', '/I+cTitTn/YbEVJBrOnQMw==:6FRNViZeWfa3GNz/ykaGvGvPlXWinyb9yDZTK32ltew=', 3),
(2, 'Admin', 'WUOa6xOlTv63Rw8O6b0gIg==:da4mvJAfrhV1HQmPI9VAW35dE2GOIcOms85FHt2EH50=', 1),
(3, 'Nimal', 'ouWSEOYIkUMDNYM8Vo/Q9g==:PfIrEqUK8qGTJI11hg8o8z8hCbfh5q5Wnb3bf5euRso=', 2),
(4, 'Judy', 'PWBYxmdqnH4llgQafPQrLQ==:qO3PvFxLKUQLdast2PzxGZCtzfURejbjrPVmMBxFa6E=', 3);

--
-- Indexes for dumped tables
--

--
-- Indexes for table `bills`
--
ALTER TABLE `bills`
  ADD PRIMARY KEY (`bill_id`),
  ADD UNIQUE KEY `uk_bills_bill_no` (`bill_no`);

--
-- Indexes for table `bill_items`
--
ALTER TABLE `bill_items`
  ADD PRIMARY KEY (`bill_item_id`),
  ADD KEY `idx_bill_items_bill_id` (`bill_id`);

--
-- Indexes for table `items`
--
ALTER TABLE `items`
  ADD PRIMARY KEY (`item_id`),
  ADD UNIQUE KEY `barcode` (`barcode`);

--
-- Indexes for table `user`
--
ALTER TABLE `user`
  ADD PRIMARY KEY (`user_id`),
  ADD UNIQUE KEY `username` (`username`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `bills`
--
ALTER TABLE `bills`
  MODIFY `bill_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT for table `bill_items`
--
ALTER TABLE `bill_items`
  MODIFY `bill_item_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=14;

--
-- AUTO_INCREMENT for table `items`
--
ALTER TABLE `items`
  MODIFY `item_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=101;

--
-- AUTO_INCREMENT for table `user`
--
ALTER TABLE `user`
  MODIFY `user_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `bill_items`
--
ALTER TABLE `bill_items`
  ADD CONSTRAINT `fk_bill_items_bill_id` FOREIGN KEY (`bill_id`) REFERENCES `bills` (`bill_id`) ON DELETE CASCADE ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
