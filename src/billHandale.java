//
//import javax.swing.table.DefaultTableModel;
//
///*
// * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
// * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
// */
//
///**
// *
// * @author mali
// */
//class billHandale{
//    private static int rowCount;
//    private static double price;
//    private static double discount; 
//    private static double subTotal;
//    private PosInterface posInterface; 
//    
//    public billHandale(PosInterface posInterface){
//        this.posInterface = posInterface;
//        rowCount = 1;
//        price = 0;
//        discount = 0;
//        subTotal = 0;
//            
//    }
//    
//    public int getRowCount(){
//        return rowCount;
//    }
//    
//    public boolean setItem(String item,String qty,String discount,String price){
//        DefaultTableModel model = posInterface.getTableModel(); 
//        model.addRow(new Object[]{ item, qty, discount, price});
//        return true;
//        
//    }
//}